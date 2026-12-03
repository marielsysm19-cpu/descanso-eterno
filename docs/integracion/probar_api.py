"""Smoke/integration tests. Use only a disposable DB; creates synthetic records."""
import datetime as dt, getpass, json, urllib.request, urllib.error, http.cookiejar, uuid, os
from decimal import Decimal
URL=os.getenv('DESCANSO_TEST_URL','http://127.0.0.1:8001/api/')
if URL != 'http://127.0.0.1:8001/api/' or os.getenv('DESCANSO_TEST_DB_CONFIRMED') != 'SI':
 raise SystemExit('Solo ejecutar contra una instancia aislada en 127.0.0.1:8001 y BD de pruebas; define DESCANSO_TEST_DB_CONFIRMED=SI tras verificarla.')
TOKEN=uuid.uuid4().hex[:8]
NAME_TOKEN=TOKEN.translate(str.maketrans('0123456789','ghijklmnop'))
ADMIN=os.getenv('DESCANSO_ADMIN_EMAIL','admin@descansoeterno.pe')
PW=getpass.getpass('Contraseña del administrador de PRUEBAS: ')
def client():return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
c=client()
def req(path,body=None,method=None,status=200,opener=c):
 q=urllib.request.Request(URL+path,data=None if body is None else json.dumps(body).encode(),headers={'Content-Type':'application/json'},method=method)
 try:
  with opener.open(q,timeout=15) as r: code=r.status;out=json.load(r)
 except urllib.error.HTTPError as e:
  code=e.code;out=json.loads(e.read())
 assert code==status,(path,code,status,out)
 print('OK',code,path);return out

def find(out,collection,key,v):return next(x for x in out['data'][collection] if x.get(key)==v)
req('state',status=401);req('login',{'email':ADMIN,'password':'invalid-password'},status=401);req('login',{'email':ADMIN,'password':PW});
assist={'nombre':'Familia prueba '+TOKEN,'telefono':'999999999','motivo':'Otra consulta','mensaje':'Prueba sintética','requestId':uuid.uuid4().hex[:16]}
first=req('assistance',assist,opener=client());assert first==req('assistance',assist,opener=client());req('assistance',{**assist,'mensaje':'Cambio'},status=400,opener=client());assert sum(x['id']==first['id'] for x in req('state')['data']['requests'])==1
sv={'name':'Servicio prueba '+TOKEN,'description':'Prueba de integración','price':1000,'active':True,'durationMinutes':120};s=find(req('services',sv),'services','name',sv['name'])['id']
cl={'name':'Cliente Prueba '+NAME_TOKEN,'documentType':'PASAPORTE','documentCountry':'PE','document':'CL'+TOKEN.upper(),'phone':'+51999999999','email':TOKEN+'@example.test','address':'Dirección ficticia','serviceId':s,'source':'Otro','contactMethod':'Llamada','funnelStage':'Entrante'}
a=find(req('clients',cl),'clients','email',cl['email'])['id'];req('clients',cl,status=409)
req('clients/'+a,{**cl,'funnelStage':'Interesado'},'PUT')
dd=dt.datetime.now(dt.timezone(dt.timedelta(hours=-5))).date().isoformat();de={'name':'Fallecido Prueba '+NAME_TOKEN,'firstName':'Fallecido','firstSurname':'Prueba '+NAME_TOKEN,'gender':'Masculino','identityStatus':'PASAPORTE_MANUAL','documentType':'PASAPORTE','documentCountry':'PE','document':'1'+str(int(TOKEN,16)%100000000).zfill(8),'deathDate':dd,'birthDate':'1980-01-01','deathPlace':'Lugar QA','relationship':'Hijo/a','certificateReference':'QA-'+TOKEN,'clientId':a};f=find(req('deceased',de),'deceased','name',de['name'])['id'];req('deceased',{**de,'deathDate':'2099-01-01'},status=400)
future=(dt.datetime.now(dt.timezone(dt.timedelta(hours=-5))).date()+dt.timedelta(days=7)).isoformat();r={'clientId':a,'deceasedId':f,'serviceId':s,'date':future,'time':'10:00'};req('reservations',{**r,'date':'2000-01-01'},status=400)
rid=next(x['id'] for x in req('reservations',r)['data']['reservations'] if x['clientId']==a);req('reservations',{**r,'time':'11:00'},status=400)
req('services/'+s,{**sv,'price':1200},'PUT');out=req('reservations/'+rid,{**r,'time':'13:00'},'PUT');assert Decimal(str(find(out,'reservations','id',rid)['price']))==Decimal(1000)
payment={'reservationId':rid,'amount':400,'method':'Efectivo','requestId':uuid.uuid4().hex[:16]}
req('payments',payment);out=req('payments',payment);assert sum(Decimal(str(x['amount'])) for x in out['data']['payments'] if x['reservationId']==rid)==Decimal(400);req('payments',{**payment,'amount':401},status=400)
req('payments',{'reservationId':rid,'amount':-1,'method':'Tarjeta'},status=400);req('payments',{'reservationId':rid,'amount':601,'method':'Tarjeta'},status=400);req('reservations/'+rid+'/cancel',{'reason':'Prueba'},status=400)
req('reservations/'+rid+'/refund',{'amount':400,'reference':'PRUEBA-'+TOKEN});req('reservations/'+rid+'/cancel',{'reason':'Prueba'});req('payments',{'reservationId':rid,'amount':1,'method':'Efectivo'},status=400)
rid2=next(x['id'] for x in req('reservations',r)['data']['reservations'] if x['clientId']==a and x['status']=='Por confirmar')
req('reservations/'+rid2+'/status',{'status':'Finalizado'},status=400)
out=req('reservations/'+rid2+'/status',{'status':'En preparación'});assert len(find(out,'reservations','id',rid2)['history'])==2
req('reservations/'+rid2+'/status',{'status':'En ceremonia'},status=400) # Un servicio futuro no puede ejecutarse.
pickup={'deceasedId':f,'clientId':a,'pickupAddress':'Prueba origen','destinationAddress':'Prueba destino','date':future,'time':'08:00','status':'Solicitado','notes':''}
rc=find(req('pickups',pickup),'pickups','deceasedId',f)['id'];req('pickups/'+rc,{**pickup,'date':'2000-01-01'},'PUT',status=400);req('pickups/'+rc,{**pickup,'date':(dt.datetime.now(dt.timezone(dt.timedelta(hours=-5))).date()+dt.timedelta(days=8)).isoformat()},'PUT')
email=TOKEN+'-op@example.test';upw='Prueba2026-'+TOKEN;req('users',{'name':'Operaciones Prueba','email':email,'password':upw,'role':'Operaciones','active':True});op=client();out=req('login',{'email':email,'password':upw},opener=op);assert not out['data']['payments'] and not out['data']['users'];assert all('price' not in v for v in out['data']['reservations']);req('clients',cl,status=403,opener=op);req('logout',{},opener=op);req('state',status=401,opener=op)
# Documentos sinteticos: no se envian a Factiliza.
for kind,number in [('DNI','1234567'),('DNI','1234567A'),('DNI','00000000'),('CE','12345678'),('PASAPORTE','ABC/123'),('RUC','20123456789'),('SIN_DOCUMENTO','12345678'),('SIN_DOCUMENTO',''),('OTRO','ABC123'),('DNI',''),('','12345678')]:
 req('clients',{**cl,'email':uuid.uuid4().hex+'@example.test','documentType':kind,'documentCountry':'PE' if kind=='PASAPORTE' else '','document':number},status=400)
passport='P'+TOKEN.upper()
new={**cl,'email':uuid.uuid4().hex+'@example.test','documentType':'PASAPORTE','documentCountry':'PE','document':passport.lower()}
new_id=find(req('clients',new),'clients','email',new['email'])['id']
assert find(req('state'),'clients','id',new_id)['document']==passport
assert find(req('state'),'clients','id',new_id)['documentType']=='PASAPORTE'
req('clients',{**new,'email':uuid.uuid4().hex+'@example.test','document':passport},status=409)
# C.E. y DNI con ceros iniciales se tratan como texto; datos ficticios y unicos.
dni=str(int(uuid.uuid4().hex[:10],16)%10000000).zfill(8)
if dni=='00000000':dni='00000001'
ce='0'+dni
for kind,number in [('DNI',dni),('CE',ce)]:
 item={**cl,'email':uuid.uuid4().hex+'@example.test','documentType':kind,'documentCountry':'PE' if kind=='PASAPORTE' else '','document':number}
 assert find(req('clients',item),'clients','email',item['email'])['document']==number
req('clients',{**cl,'email':uuid.uuid4().hex+'@example.test','name':'1234'},status=400)
req('deceased',{**de,'deathDate':'1899-12-31'},status=400)
req('deceased',{**de,'documentType':'SIN_DOCUMENTO','documentCountry':'','document':''},status=400)
req('deceased',{**de,'documentType':'OTRO','documentCountry':'','document':'ABC123'},status=400)
req('deceased',{**de,'documentType':'RUC','documentCountry':'','document':'20552103816'},status=400)
req('documents/lookup',{'documentType':'DNI','document':'123'},status=400)
req('documents/lookup',{'documentType':'DNI','document':'123'},status=401,opener=client())
# QA03: pasaporte con país, nacimiento, confirmación y recursos compartidos.
req('clients',{**new,'email':uuid.uuid4().hex+'@example.test','documentCountry':''},status=400)
req('clients',{**new,'email':uuid.uuid4().hex+'@example.test','documentCountry':'CL'}) # mismo número, país distinto
req('deceased',{**de,'document':'2'+str(int(TOKEN,16)%100000000).zfill(8),'birthDate':'2099-01-01'},status=400)
req('pickups',{**pickup,'destinationAddress':pickup['pickupAddress']},status=400)
req('pickups',pickup,status=400) # otro traslado abierto de la misma persona
# Crear dos servicios que consumen la misma sala y el mismo stock.
resource={'name':'Sala QA '+TOKEN,'kind':'REUTILIZABLE','capacity':1,'bufferMinutes':30,'active':True}
room=find(req('resources',resource),'resources','name',resource['name'])['id']
stock={'name':'Ataúd QA '+TOKEN,'kind':'CONSUMIBLE','capacity':1,'bufferMinutes':0,'active':True}
coffin=find(req('resources',stock),'resources','name',stock['name'])['id']
sa={**sv,'name':'Integral QA '+TOKEN,'serviceKind':'INTEGRAL','resourceIds':[room,coffin],'durationMinutes':240};sid=find(req('services',sa),'services','name',sa['name'])['id']
sb={**sa,'name':'Integral B QA '+TOKEN};sid2=find(req('services',sb),'services','name',sb['name'])['id']
f2=find(req('deceased',{**de,'name':'Segunda Persona '+NAME_TOKEN,'firstName':'Segunda','firstSurname':'Persona '+NAME_TOKEN,'document':'3'+str(int(TOKEN,16)%100000000).zfill(8),'certificateReference':''}),'deceased','name','Segunda Persona '+NAME_TOKEN)['id']
f3=find(req('deceased',{**de,'name':'Tercera Persona '+NAME_TOKEN,'firstName':'Tercera','firstSurname':'Persona '+NAME_TOKEN,'document':'4'+str(int(TOKEN,16)%100000000).zfill(8)}),'deceased','name','Tercera Persona '+NAME_TOKEN)['id']
fd=(dt.date.fromisoformat(future)+dt.timedelta(days=2)).isoformat()
plan={'clientId':a,'deceasedId':f2,'serviceId':sid,'date':fd,'time':'09:00','wakeStart':fd+'T09:00','wakeEnd':fd+'T10:00','dispositionType':'Entierro','dispositionAt':fd+'T11:00'}
req('reservations',{**plan,'dispositionAt':fd+'T09:30'},status=400)
rr=find(req('reservations',plan),'reservations','deceasedId',f2)['id']
req('reservations/'+rr+'/status',{'status':'En preparación'},status=400) # sin certificado
req('reservations',{**plan,'deceasedId':f3,'serviceId':sid2},status=400) # último recurso
req('reservations/'+rr+'/cancel',{'reason':'Liberación QA'})
rr2=find(req('reservations',{**plan,'deceasedId':f3,'serviceId':sid2}),'reservations','deceasedId',f3)['id']
assert find(req('state'),'resources','id',coffin)['available']==0
# La sala ocupada bloquea incluso cuando stock aumenta; preparación de 30 min.
req('resources/'+coffin,{**stock,'capacity':2},'PUT')
req('reservations',{**plan,'time':'13:00','wakeStart':fd+'T13:00','wakeEnd':fd+'T14:00','dispositionAt':fd+'T15:00'},status=400)
req('reservations',{**plan,'time':'13:30','wakeStart':fd+'T13:30','wakeEnd':fd+'T14:30','dispositionAt':fd+'T15:30'})
assert any(x['recordId']==rr2 for x in req('state')['data']['audit'])
req('login',{'email':email,'password':upw},opener=op);assert req('state',opener=op)['data']['audit']==[];req('resources',resource,status=403,opener=op);req('services/'+s,{**sv,'price':99},'PUT',status=403,opener=op);req('logout',{},opener=op)
# Concurrencia real: dos sesiones simultáneas compiten por una unidad nueva.
from concurrent.futures import ThreadPoolExecutor
from threading import Barrier
res2={**resource,'name':'Sala simultánea QA '+TOKEN,'bufferMinutes':0};only=find(req('resources',res2),'resources','name',res2['name'])['id']
sc={**sv,'name':'Concurrencia QA '+TOKEN,'resourceIds':[only]};cid=find(req('services',sc),'services','name',sc['name'])['id']
barrier=Barrier(2)
def attempt(fallecido):
 opener=client();req('login',{'email':ADMIN,'password':PW},opener=opener);barrier.wait(timeout=15)
 q=urllib.request.Request(URL+'reservations',data=json.dumps({'clientId':a,'deceasedId':fallecido,'serviceId':cid,'date':fd,'time':'20:00'}).encode(),headers={'Content-Type':'application/json'},method='POST')
 try:
  with opener.open(q,timeout=30) as response:return response.status
 except urllib.error.HTTPError as e:return e.code
with ThreadPoolExecutor(max_workers=2) as pool:codes=list(pool.map(attempt,[f2,f3]))
assert sorted(codes)==[200,400],codes
print('OK concurrencia: exactamente una reserva del último recurso')
req('logout',{});req('state',status=401);print('Pruebas API completadas; consulta real Factiliza pendiente.')
