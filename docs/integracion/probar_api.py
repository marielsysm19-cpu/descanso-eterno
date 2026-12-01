"""Smoke/integration tests. Use only a disposable DB; creates synthetic records."""
import datetime as dt, getpass, json, urllib.request, urllib.error, http.cookiejar, uuid, os
from decimal import Decimal
URL=os.getenv('DESCANSO_TEST_URL','http://127.0.0.1:8001/api/')
if URL != 'http://127.0.0.1:8001/api/' or os.getenv('DESCANSO_TEST_DB_CONFIRMED') != 'SI':
 raise SystemExit('Solo ejecutar contra una instancia aislada en 127.0.0.1:8001 y BD de pruebas; define DESCANSO_TEST_DB_CONFIRMED=SI tras verificarla.')
TOKEN=uuid.uuid4().hex[:8]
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
cl={'name':'Cliente Prueba '+TOKEN,'document':'','phone':'+51999999999','email':TOKEN+'@example.test','address':'Dirección ficticia','serviceId':s,'source':'Otro','contactMethod':'Llamada','funnelStage':'Entrante'}
a=find(req('clients',cl),'clients','email',cl['email'])['id'];req('clients',cl,status=409)
req('clients/'+a,{**cl,'funnelStage':'Interesado'},'PUT')
dd=dt.date.today().isoformat();de={'name':'Fallecido Prueba '+TOKEN,'document':'','deathDate':dd,'clientId':a};f=find(req('deceased',de),'deceased','name',de['name'])['id'];req('deceased',{**de,'deathDate':'2099-01-01'},status=400)
future=(dt.date.today()+dt.timedelta(days=7)).isoformat();r={'clientId':a,'deceasedId':f,'serviceId':s,'date':future,'time':'10:00'};req('reservations',{**r,'date':'2000-01-01'},status=400)
rid=next(x['id'] for x in req('reservations',r)['data']['reservations'] if x['clientId']==a);req('reservations',{**r,'time':'11:00'},status=400)
req('services/'+s,{**sv,'price':1200},'PUT');out=req('reservations/'+rid,{**r,'time':'13:00'},'PUT');assert Decimal(str(find(out,'reservations','id',rid)['price']))==Decimal(1000)
payment={'reservationId':rid,'amount':400,'method':'Efectivo','requestId':uuid.uuid4().hex[:16]}
req('payments',payment);out=req('payments',payment);assert sum(Decimal(str(x['amount'])) for x in out['data']['payments'] if x['reservationId']==rid)==Decimal(400);req('payments',{**payment,'amount':401},status=400)
req('payments',{'reservationId':rid,'amount':601,'method':'Tarjeta'},status=400);req('reservations/'+rid+'/cancel',{'reason':'Prueba'},status=400)
req('reservations/'+rid+'/refund',{'amount':400,'reference':'PRUEBA-'+TOKEN});req('reservations/'+rid+'/cancel',{'reason':'Prueba'});req('payments',{'reservationId':rid,'amount':1,'method':'Efectivo'},status=400)
rid2=next(x['id'] for x in req('reservations',r)['data']['reservations'] if x['clientId']==a and x['status']=='Por confirmar')
req('reservations/'+rid2+'/status',{'status':'Finalizado'},status=400)
for st in ['En preparación','En ceremonia','Finalizado']:out=req('reservations/'+rid2+'/status',{'status':st})
assert len(find(out,'reservations','id',rid2)['history'])==4
pickup={'deceasedId':f,'clientId':a,'pickupAddress':'Prueba origen','destinationAddress':'Prueba destino','date':future,'time':'08:00','status':'Solicitado','notes':''}
rc=find(req('pickups',pickup),'pickups','deceasedId',f)['id'];req('pickups/'+rc,{**pickup,'date':'2000-01-01'},'PUT',status=400);req('pickups/'+rc,{**pickup,'date':(dt.date.today()+dt.timedelta(days=8)).isoformat()},'PUT')
email=TOKEN+'-op@example.test';upw='Prueba2026-'+TOKEN;req('users',{'name':'Operaciones Prueba','email':email,'password':upw,'role':'Operaciones','active':True});op=client();out=req('login',{'email':email,'password':upw},opener=op);assert not out['data']['payments'] and not out['data']['users'];assert all('price' not in v for v in out['data']['reservations']);req('clients',cl,status=403,opener=op);req('logout',{},opener=op);req('state',status=401,opener=op)
req('logout',{});req('state',status=401);print('Pruebas API completadas; falta validación visual y concurrencia.')
