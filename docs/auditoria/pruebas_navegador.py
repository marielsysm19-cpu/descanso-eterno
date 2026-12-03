"""Descanso Eterno: pruebas E2E en Chromium, solo en PostgreSQL QA.
Los cambios se realizan mediante la interfaz; GET /api/state verifica persistencia.
No borra registros. Cada ejecucion crea datos sinteticos identificados por token.
"""
import os, sys, json, csv, getpass, uuid, datetime as dt, time
from pathlib import Path
from playwright.sync_api import sync_playwright, expect

BASE = 'http://127.0.0.1:8001'
if os.getenv('DESCANSO_TEST_DB_CONFIRMED') != 'SI':
    sys.exit('Confirma primero que el servidor 8001 usa descanso_eterno_qa; define DESCANSO_TEST_DB_CONFIRMED=SI.')
TOKEN = uuid.uuid4().hex[:10]
NAME_TOKEN = TOKEN.translate(str.maketrans('0123456789','ghijklmnop'))
OUT = Path(os.getenv('DESCANSO_E2E_OUT', str(Path.home() / 'Downloads'))) / ('Descanso_Eterno_Evidencias_' + TOKEN)
OUT.mkdir(parents=True, exist_ok=False)
ADMIN = os.getenv('DESCANSO_ADMIN_EMAIL', 'admin@descansoeterno.pe')
PW = getpass.getpass('Contraseña del administrador de PRUEBAS: ')
if not PW: sys.exit('Contraseña vacía.')
# Peru tiene UTC-05 todo el año; no depende de datos de zona horaria de Windows.
TODAY = dt.datetime.now(dt.timezone(dt.timedelta(hours=-5))).date()
FUTURE = (TODAY + dt.timedelta(days=7)).isoformat()
N = {'service':'Servicio QA '+TOKEN, 'client':'Cliente QA '+NAME_TOKEN,
     'deceased':'Fallecido QA '+NAME_TOKEN, 'email':TOKEN+'@example.test',
     'user':'Operador QA '+TOKEN, 'useremail':TOKEN+'-op@example.test',
     'userpw':'QA-Auto-'+uuid.uuid4().hex}
results = []; js_errors = []; ids = {}; page = None; ctx = None

def check(condition, msg):
    if not condition: raise AssertionError(msg)

def state():
    r = ctx.request.get(BASE+'/api/state', timeout=10000)
    check(r.status == 200, 'GET state: HTTP '+str(r.status))
    return r.json()['data']

def find(coll, **kw):
    matches = [x for x in state()[coll] if all(x.get(k)==v for k,v in kw.items())]
    check(len(matches)==1, f'{coll}: se esperaba un registro con {kw}; encontrados {len(matches)}')
    return matches[0]

def view(name):
    page.locator(f'[data-view="{name}"]').click()
    expect(page.locator('#view-'+name)).to_be_visible()
    # El buscador mantiene filtros anteriores; reiniciar solo los controles de UI.
    filt = page.locator(f'#view-{name} [data-table-filter]')
    if filt.count(): filt.fill('')

def field(name): return page.locator('#record-form [name="'+name+'"]')

def form_open(viewname, typ, ident=None):
    view(viewname)
    selector = f'[data-quick="{typ}"]' if ident is None else f'[data-edit="{typ}"][data-id="{ident}"]'
    page.locator('#view-'+viewname+' '+selector).click()
    expect(page.locator('#record-dialog')).to_be_visible()

def set_fields(**values):
    for k,v in values.items():
        el = field(k)
        typ = el.get_attribute('type')
        if isinstance(v,bool): el.set_checked(v)
        elif el.evaluate('(e)=>e.tagName') == 'SELECT': el.select_option(str(v))
        else: el.fill(str(v))

def submit(path, method='POST', status=200):
    with page.expect_response(lambda r: r.url == BASE+'/api/'+path and r.request.method==method, timeout=12000) as info:
        page.locator('#record-form [type=submit]').click()
    r=info.value
    check(r.status==status, f'{method} {path}: HTTP {r.status}, esperado {status}; {r.text()[:350]}')
    if status==200: expect(page.locator('#record-dialog')).to_be_hidden()
    else: expect(page.locator('#form-message')).not_to_be_empty()

def close_form():
    if page.locator('#record-dialog').is_visible(): page.locator('#record-dialog .close-dialog').click()
    if page.locator('#detail-dialog').is_visible(): page.locator('#detail-close').click()

def login(p, email, password, valid=True):
    p.goto(BASE+'/sistema.html', wait_until='domcontentloaded')
    expect(p.locator('#login-screen')).to_be_visible()
    p.locator('#login-email').fill(email); p.locator('#login-password').fill(password)
    with p.expect_response(lambda r:r.url==BASE+'/api/login' and r.request.method=='POST') as inf:
        p.locator('#login-form [type=submit]').click()
    check(inf.value.status==(200 if valid else 401),'Respuesta de inicio de sesión inesperada')
    if valid:
        expect(p.locator('#app-shell')).to_be_visible()
        expect(p.locator('#view-dashboard h1')).to_contain_text('Bienvenido')
        # No dejar contraseña escrita en el DOM para capturas.
        p.locator('#login-password').evaluate('(e)=>e.value=""')
    else:
        expect(p.locator('#login-error')).to_contain_text('Credenciales incorrectas')
        p.locator('#login-password').fill('')

def shot(code, suffix):
    target = OUT/(code+'_'+suffix+'.png')
    try:
        page.screenshot(path=str(target), timeout=5000, animations='disabled', mask=[page.locator('input[type=password]')])
        return target.name
    except Exception: return ''

def run(code, hu, name, fn, deps=()):
    start=time.monotonic(); before=len(js_errors); evidence=''; detail=''
    failed=[d for d in deps if not any(x['id']==d and x['estado']=='APROBADO' for x in results)]
    if failed:
        status='BLOQUEADO'; detail='Depende de '+', '.join(failed)
    else:
        try:
            fn(); status='APROBADO'; detail='Resultado esperado comprobado.'
            if len(js_errors)>before:
                raise AssertionError('Error JavaScript no controlado: '+js_errors[-1])
        except Exception as e:
            status='FALLIDO'; detail=str(e).replace(PW,'[oculto]').replace(N['userpw'],'[oculto]')[:1600]
        evidence=shot(code,status.lower())
        try: close_form()
        except Exception: pass
    results.append(dict(id=code,hu=hu,prueba=name,estado=status,segundos=round(time.monotonic()-start,2),detalle=detail,captura=evidence))
    print(f'{status:10} {code} [{hu}] {name}',flush=True)
    if status!='APROBADO': print('  '+detail[:400],flush=True)
    persist()

def persist():
    (OUT/'resultados.json').write_text(json.dumps(results,ensure_ascii=False,indent=2),encoding='utf-8')
    with (OUT/'resultados.csv').open('w',newline='',encoding='utf-8-sig') as f:
        w=csv.DictWriter(f,fieldnames=['id','hu','prueba','estado','segundos','detalle','captura']);w.writeheader();w.writerows(results)

def t_login():
    login(page,ADMIN,'invalid-password',False); login(page,ADMIN,PW)
    expect(page.locator('.prototype-pill')).to_have_text('PostgreSQL')

def t_service():
    form_open('services','service'); set_fields(name=N['service'],description='Prueba automatizada '+TOKEN,price=1000,durationMinutes=120,active=True)
    submit('services'); ids['service']=find('services',name=N['service'])['id']
    expect(page.locator('#services-grid article').filter(has_text=N['service'])).to_be_visible()

def t_catalog():
    view('services'); expect(page.locator('#services-grid article').filter(has_text=N['service'])).to_contain_text('Disponible')

def t_client():
    form_open('clients','client'); set_fields(name=N['client'],documentType='PASAPORTE',documentCountry='PE',document='CL'+TOKEN.upper(),phone='+51999999999',email=N['email'],address='Dirección ficticia QA '+TOKEN,serviceId=ids['service'],source='Otro',contactMethod='Llamada')
    submit('clients'); ids['client']=find('clients',email=N['email'])['id']
    expect(page.locator('#clients-table tbody tr').filter(has_text=N['email'])).to_be_visible()

def t_map():
    form_open('clients','client',ids['client']); addr='Dirección ficticia mapa '+TOKEN
    field('address').fill(addr)
    # Se verifica el iframe y su URL; las peticiones externas se bloquean en este QA.
    from urllib.parse import parse_qs, urlparse
    iframe=page.locator('.client-map iframe'); expect(iframe).to_be_visible()
    expect(iframe).to_have_attribute('src',__import__('re').compile('mapa%20'+TOKEN))
    u=urlparse(iframe.get_attribute('src'));check(u.hostname=='maps.google.com' and parse_qs(u.query).get('q')==[addr], 'URL del mapa no coincide con la dirección')
    close_form()

def t_client_edit():
    form_open('clients','client',ids['client']);set_fields(funnelStage='Interesado');submit('clients/'+ids['client'],'PUT')
    check(find('clients',id=ids['client'])['funnelStage']=='Interesado','Etapa no persistida')
    expect(page.locator('#clients-table tbody tr').filter(has_text=N['email'])).to_contain_text('Interesado')

def t_deceased():
    form_open('deceased','deceased');set_fields(documentType='PASAPORTE',documentCountry='PE',document='5'+str(int(TOKEN,16)%100000000).zfill(8),firstName='Fallecido',firstSurname='QA '+NAME_TOKEN,gender='Masculino',birthDate='1980-01-01',deathDate=TODAY.isoformat(),deathPlace='Lugar QA',relationship='Hijo/a',certificateReference='QA-'+TOKEN,clientId=ids['client']);submit('deceased')
    ids['deceased']=find('deceased',name=N['deceased'])['id'];check(find('deceased',id=ids['deceased'])['clientId']==ids['client'],'Asociación incorrecta')
    expect(page.locator('#deceased-table tbody tr').filter(has_text=N['deceased'])).to_be_visible()

def t_deceased_document_map():
    form_open('deceased','deceased')
    set_fields(documentType='PASAPORTE',documentCountry='US')
    doc=field('document')

    doc.press_sequentially('ABCD1234567890')
    expect(doc).to_have_value('A12345678')

    doc.fill('')
    doc.press_sequentially('12A34567890')
    expect(doc).to_have_value('123456789')

    set_fields(documentCountry='BR')
    doc.press_sequentially('A1BC123456789')
    expect(doc).to_have_value('AB123456')

    set_fields(documentCountry='PE')
    doc.press_sequentially('A123B4567890')
    expect(doc).to_have_value('123456789')

    set_fields(documentType='DNI')
    doc.press_sequentially('A123B456789')
    expect(doc).to_have_value('12345678')

    set_fields(documentType='CE')
    doc.press_sequentially('A123B4567890')
    expect(doc).to_have_value('123456789')

    address='Lugar QA mapa '+TOKEN
    set_fields(deathPlace=address)

    iframe=page.locator('#record-form .client-map iframe')
    expect(iframe).to_be_visible()
    expect(iframe).to_have_attribute('src',__import__('re').compile('mapa%20'+TOKEN))

    set_fields(deathPlace='')
    expect(page.locator('#record-form .client-map .map-placeholder')).to_be_visible()

    close_form()

def t_death_negative():
    form_open('deceased','deceased');set_fields(documentType='PASAPORTE',documentCountry='PE',document='6'+str(int(TOKEN,16)%100000000).zfill(8),firstName='Futuro',firstSurname='QA '+NAME_TOKEN,gender='Masculino',deathDate='2099-01-01',clientId=ids['client']);check(not field('deathDate').evaluate('(e)=>e.checkValidity()'),'Fecha futura aceptada por formulario');page.locator('#record-form [type=submit]').click()
    check(not any(x['name']=='Futuro QA '+NAME_TOKEN for x in state()['deceased']),'Fecha inválida persistida')

def reservation(key, hour):
    form_open('reservations','reservation');set_fields(clientId=ids['client'],deceasedId=ids['deceased'],serviceId=ids['service'],date=FUTURE,time=hour);submit('reservations')
    matches=[x for x in state()['reservations'] if x['clientId']==ids['client'] and x['date']==FUTURE and x['time'][:5]==hour]
    check(len(matches)==1,'No se encontró reserva única');ids[key]=matches[0]['id']
    expect(page.locator('#reservations-table tbody tr').filter(has_text=ids[key])).to_be_visible()

def t_reservation(): reservation('reservation','10:00')
def t_consult():
    view('reservations');page.locator('[data-table-filter=reservations-table]').fill(ids['reservation']);row=page.locator('#reservations-table tbody tr:visible');expect(row).to_have_count(1);expect(row).to_contain_text(N['client']);row.locator('[data-detail]').click();expect(page.locator('#detail-content')).to_contain_text(ids['reservation']);close_form()

def t_res_edit():
    form_open('reservations','reservation',ids['reservation']);set_fields(time='13:00');submit('reservations/'+ids['reservation'],'PUT');check(find('reservations',id=ids['reservation'])['time'][:5]=='13:00','Hora no persistida')

def t_payment():
    form_open('payments','payment');set_fields(reservationId=ids['reservation'],amount=400,method='Efectivo');submit('payments')
    check(sum(float(x['amount']) for x in state()['payments'] if x['reservationId']==ids['reservation'])==400,'Abono incorrecto')
    expect(page.locator('#payments-table tbody tr').filter(has_text=ids['reservation'])).to_be_visible()
    view('reservations');page.locator(f'[data-detail="{ids["reservation"]}"]').click();expect(page.locator('#detail-content')).to_contain_text('Saldo:');check('600' in page.locator('#detail-content').inner_text().split('Saldo:')[-1],'Saldo esperado S/ 600');close_form()

def t_payment_negative():
    form_open('payments','payment');set_fields(reservationId=ids['reservation'],amount=601,method='Tarjeta');submit('payments',status=400)
    check(sum(float(x['amount']) for x in state()['payments'] if x['reservationId']==ids['reservation'])==400,'Sobrepago persistido')

def t_status():
    view('tracking'); page.once('dialog',lambda d:d.accept());
    with page.expect_response(lambda r:r.url==BASE+'/api/reservations/'+ids['reservation']+'/status' and r.request.method=='POST') as info:
        page.locator(f'[data-status-for="{ids["reservation"]}"]').select_option('En preparación')
    check(info.value.status==200,'Cambio de estado rechazado');expect(page.locator('#tracking-grid article').filter(has_text=ids['reservation']).locator('.status-pill')).to_have_text('En preparación')
    check(find('reservations',id=ids['reservation'])['status']=='En preparación','Estado no persistido')

def t_status_query():
    view('tracking');page.locator('#tracking-search').fill(ids['reservation']);expect(page.locator('#tracking-grid article')).to_have_count(1);expect(page.locator('#tracking-grid .status-pill')).to_have_text('En preparación')

def t_history():
    view('tracking');card=page.locator('#tracking-grid article').filter(has_text=ids['reservation']);expect(card.locator('.history li')).to_have_count(2);expect(card.locator('.history')).to_contain_text('Por confirmar');expect(card.locator('.history')).to_contain_text('En preparación')

def t_service_edit():
    form_open('services','service',ids['service']);set_fields(price=1200);submit('services/'+ids['service'],'PUT');check(float(find('services',id=ids['service'])['price'])==1200,'Precio no actualizado');check(float(find('reservations',id=ids['reservation'])['price'])==1000,'Cambió el precio contratado')

def t_cancel():
    reservation('cancel','16:00');rid=ids['cancel'];page.once('dialog',lambda d:d.accept('Cancelación QA '+TOKEN))
    with page.expect_response(lambda r:r.url==BASE+'/api/reservations/'+rid+'/cancel' and r.request.method=='POST') as info:
        page.locator(f'[data-cancel="{rid}"]').click()
    check(info.value.status==200,'Cancelación rechazada');expect(page.locator('#reservations-table tbody tr').filter(has_text=rid).locator('.status-pill')).to_have_text('Cancelada');check(find('reservations',id=rid)['status']=='Cancelada','Cancelación no persistida')

def t_user():
    form_open('users','user');set_fields(name=N['user'],email=N['useremail'],role='Operaciones',active=True,password=N['userpw']);submit('users');ids['user']=find('users',email=N['useremail'])['id'];expect(page.locator('#users-table tbody tr').filter(has_text=N['useremail'])).to_contain_text('Operaciones')

def t_roles():
    form_open('users','user',ids['user']);set_fields(role='Atención',password='');submit('users/'+ids['user'],'PUT');check(find('users',id=ids['user'])['role']=='Atención','Rol no actualizado')
    form_open('users','user',ids['user']);set_fields(role='Operaciones',password='');submit('users/'+ids['user'],'PUT')
    other=ctx.browser.new_context(viewport={'width':1280,'height':900},timezone_id='America/Lima')
    other.route('**/*',lambda r:r.continue_() if r.request.url.startswith(BASE+'/') else r.abort())
    try:
        p=other.new_page();login(p,N['useremail'],N['userpw']);expect(p.locator('[data-view=users]')).to_be_hidden();expect(p.locator('[data-view=payments]')).to_be_hidden();expect(p.locator('[data-view=tracking]')).to_be_visible()
        check(other.request.get(BASE+'/api/state').json()['data']['users']==[],'Usuario de Operaciones recibe datos de usuarios')
        p.screenshot(path=str(OUT/'E2E-20_perfil_operaciones.png'),mask=[p.locator('input[type=password]')])
    finally: other.close()

def t_dashboard():
    page.reload(wait_until='domcontentloaded');expect(page.locator('#app-shell')).to_be_visible();view('dashboard');d=state();expected=[sum(x['status'] not in ('Finalizado','Cancelada') for x in d['reservations']),len(d['clients']),sum(x['active'] for x in d['services']),len(d['pickups'])]
    expect(page.locator('#metrics .metric-card strong')).to_have_text([str(x) for x in expected]);view('clients');expect(page.locator('#clients-table tbody tr').filter(has_text=N['email'])).to_be_visible()

def t_document_lookup():
    form_open('clients','client'); check(field('documentType').locator('option').evaluate_all('(opts)=>opts.map(o=>o.value)')==['','DNI','CE','PASAPORTE','RUC'],'Tipos de documento incorrectos'); set_fields(documentType='DNI',document='12345678')
    # Simulacion explicita del endpoint interno: no se consultan datos personales ni se usa token.
    url=BASE+'/api/documents/lookup'
    def respond(route):
        check(route.request.post_data_json=={'documentType':'DNI','document':'12345678'},'Consulta incorrecta')
        route.fulfill(status=200,json={'name':'Persona Ficticia QA'})
    page.route(url,respond)
    try:
        field('document').press('Enter');expect(field('name')).to_have_value('Persona Ficticia QA')
        expect(page.locator('#record-dialog')).to_be_visible()
    finally:page.unroute(url,respond)
    set_fields(documentType='PASAPORTE',documentCountry='PE',document='PX'+TOKEN.upper());expect(field('document')).to_have_value('PX'+TOKEN.upper())
    check(field('document').evaluate('(e)=>e.checkValidity()'),'Pasaporte alfanumerico invalido')
    close_form()

def t_document_fallback():
    form_open('clients','client');set_fields(documentType='CE',document='012345678')
    url=BASE+'/api/documents/lookup'
    handler=lambda route:route.fulfill(status=503,json={'error':'Consulta externa no disponible'})
    page.route(url,handler)
    try:
        field('document').press('Enter');expect(page.locator('#record-form .field-help').filter(has_text='Puedes continuar manualmente')).to_be_visible()
        set_fields(name='Registro Manual');expect(field('name')).to_have_value('Registro Manual')
    finally:page.unroute(url,handler)
    close_form()

def t_birth_negative():
    form_open('deceased','deceased');set_fields(documentType='PASAPORTE',documentCountry='PE',document='7'+str(int(TOKEN,16)%100000000).zfill(8),firstName='Nacimiento',firstSurname='QA '+NAME_TOKEN,gender='Masculino',deathDate=TODAY.isoformat(),birthDate='2099-01-01',clientId=ids['client'])
    check(not field('birthDate').evaluate('(e)=>e.checkValidity()'),'Nacimiento posterior aceptado')
    close_form()

def t_logout():
    page.locator('#logout').click();expect(page.locator('#login-screen')).to_be_visible();check(ctx.request.get(BASE+'/api/state').status==401,'Sesión no cerrada')

CASES=[
('E2E-01','CV-28','Inicio de sesión válido e inválido',t_login,()),
('E2E-02','CV-13','Registrar servicio desde formulario',t_service,('E2E-01',)),
('E2E-03','HU05','Consultar catálogo',t_catalog,('E2E-02',)),
('E2E-04','CV-9','Registrar cliente desde formulario',t_client,('E2E-02',)),
('E2E-05','CV-9','Mapa: iframe y actualización de dirección',t_map,('E2E-04',)),
('E2E-06','HU03','Modificar etapa del cliente',t_client_edit,('E2E-04',)),
('E2E-07','CV-10','Registrar fallecido asociado al cliente',t_deceased,('E2E-04',)),
('E2E-26','CV-10','Validar documentos y mapa del fallecido',t_deceased_document_map,('E2E-04',)),
('E2E-08','CV-10','Rechazar fecha de fallecimiento futura',t_death_negative,('E2E-04',)),
('E2E-25','CV-10','Nacimiento posterior al fallecimiento rechazado',t_birth_negative,('E2E-04',)),
('E2E-09','CV-16','Registrar reserva',t_reservation,('E2E-07',)),
('E2E-10','CV-17','Consultar reserva y detalle',t_consult,('E2E-09',)),
('E2E-11','HU09','Modificar horario de reserva',t_res_edit,('E2E-09',)),
('E2E-12','CV-20','Registrar abono y consultar saldo',t_payment,('E2E-09',)),
('E2E-13','CV-20','Rechazar sobrepago',t_payment_negative,('E2E-12',)),
('E2E-14','HU12','Cambiar estado operativo',t_status,('E2E-09',)),
('E2E-15','HU13','Consultar estado operativo',t_status_query,('E2E-14',)),
('E2E-16','HU14','Consultar historial de estados',t_history,('E2E-14',)),
('E2E-17','HU06','Modificar servicio y conservar precio contratado',t_service_edit,('E2E-09',)),
('E2E-18','HU11','Cancelar reserva sin pagos',t_cancel,('E2E-07',)),
('E2E-19','CV-29','Registrar usuario de pruebas',t_user,('E2E-01',)),
('E2E-20','HU17','Modificar rol y verificar permisos',t_roles,('E2E-19',)),
('E2E-21','Complementaria','Indicadores y persistencia tras recarga',t_dashboard,('E2E-04',)),
('E2E-23','CV-9','Autocompletar con Enter (respuesta simulada)',t_document_lookup,('E2E-01',)),
('E2E-24','CV-9','Registro manual si consulta falla (simulada)',t_document_fallback,('E2E-01',)),
('E2E-22','CV-28','Cerrar sesión',t_logout,('E2E-01',)),
]

def main():
    global page,ctx
    with sync_playwright() as pw:
        browser=pw.chromium.launch(headless=os.getenv('CI') == 'true')
        try:
            ctx=browser.new_context(viewport={'width':1440,'height':960},timezone_id='America/Lima')
            # Evita enviar direcciones de QA o descargar recursos externos. Solo el proveedor externo se simula/bloquea.
            ctx.route('**/*',lambda r:r.continue_() if r.request.url.startswith(BASE+'/') else r.abort())
            page=ctx.new_page();page.set_default_timeout(8000);page.set_default_navigation_timeout(15000)
            page.on('pageerror',lambda e:js_errors.append(str(e)))
            for code,hu,name,fn,deps in CASES: run(code,hu,name,fn,deps)
        finally: browser.close()
    totals={s:sum(x['estado']==s for x in results) for s in ['APROBADO','FALLIDO','BLOQUEADO']}
    print('\nRESUMEN:',json.dumps(totals,ensure_ascii=False));print('Evidencias:',OUT)
    print('Mapa: se comprobó estructura y URL; no la carga remota de Google Maps.')
    print('Datos QA creados; no se eliminan registros. Sin pruebas de concurrencia en esta suite.')
    sys.exit(1 if totals['FALLIDO'] or totals['BLOQUEADO'] else 0)

if __name__=='__main__':main()
