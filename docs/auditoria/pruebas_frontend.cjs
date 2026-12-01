// Tests of actual JavaScript handlers in an isolated simulated DOM; not browser E2E.
const fs = require('node:fs'), path = require('node:path'), vm = require('node:vm'), assert = require('node:assert/strict'), {webcrypto} = require('node:crypto');
const root = process.env.DESCANSO_TEST_ROOT || path.resolve(__dirname, '../..');
function setup(file, formSelector, payload) {
  const elements = new Map(), calls = [], pending = [];
  function element(key) {
    if (!elements.has(key)) elements.set(key, {handlers: {}, disabled:false, value:'', textContent:'', hidden:false,
      addEventListener(type, fn) { this.handlers[type]=fn; }, querySelector(sel) {return element(key+' '+sel);}, querySelectorAll(){return [];},
      classList:{add(){},remove(){},toggle(){}}, setAttribute(){}, reset(){this.resetCount=(this.resetCount||0)+1;}, close(){this.closed=(this.closed||0)+1;}, dispatchEvent(){}});
    return elements.get(key);
  }
  const doc={querySelector:element,querySelectorAll(){return [];},addEventListener(){},body:element('body')};
  const ctx=vm.createContext({document:doc, crypto:webcrypto, console, Intl, Date, Uint8Array, setTimeout, clearTimeout,
    FormData:class {constructor(){this.data=new Map(Object.entries(payload));} get(k){return this.data.get(k)??null;} set(k,v){this.data.set(k,v);} [Symbol.iterator](){return this.data[Symbol.iterator]();}},
    Event:class{},IntersectionObserver:class{observe(){}},fetch(url,opts){
      if(url==='/api/state')return Promise.reject(new Error('No session'));
      calls.push({url,body:JSON.parse(opts.body)});
      return new Promise(resolve=>pending.push(resolve));
    }});
  vm.runInContext(fs.readFileSync(path.join(root,file),'utf8'),ctx);
  return {ctx,element,calls,pending,submit:()=>element(formSelector).handlers.submit({preventDefault(){}})};
}
(async()=>{
  if(process.argv.includes('--baseline')) {
    const a=setup('frontend/app.js','#assistance-form',{nombre:'Familia QA',telefono:'999999999',motivo:'Otra consulta',mensaje:'Prueba'});
    const first=a.submit(), second=a.submit();assert.equal(a.calls.length,2);
    for(const resolve of a.pending)resolve({ok:true,json:async()=>({id:'AS-TEST'})});await Promise.all([first,second]);
    console.log('BASELINE DEFECT REPRODUCED: dos envíos de asistencia crean dos peticiones HTTP');return;
  }
  const a=setup('frontend/app.js','#assistance-form',{nombre:'Familia QA',telefono:'999999999',motivo:'Otra consulta',mensaje:'Prueba'});
  const p=a.submit();await a.submit();assert.equal(a.calls.length,1);assert.equal(a.element('#assistance-form [type=submit]').disabled,true);
  a.pending.shift()({ok:false,json:async()=>({error:'Respuesta perdida'})});await p;
  const q=a.submit();assert.equal(a.calls.length,2);assert.equal(a.calls[0].body.requestId,a.calls[1].body.requestId);assert.match(a.calls[0].body.requestId,/^[0-9a-f]{16}$/);
  a.pending.shift()({ok:true,json:async()=>({id:'AS-TEST'})});await q;assert.equal(a.element('#assistance-form [type=submit]').disabled,false);assert.equal(a.element('#assistance-form').resetCount,1);
  const r=a.submit();assert.notEqual(a.calls[2].body.requestId,a.calls[1].body.requestId);a.pending.shift()({ok:true,json:async()=>({id:'AS-TEST2'})});await r;console.log('PASS JS-01 asistencia: envío único, reintento conserva clave, operación nueva cambia clave');
  const s=setup('frontend/system.js','#record-form',{reservationId:'RS-TEST',amount:'100',method:'Efectivo'});
  vm.runInContext("currentType='payment'; editingId=null; paymentRequestId=newRequestId(); applyState=()=>{}; showToast=()=>{};",s.ctx);
  const p1=s.submit();await s.submit();assert.equal(s.calls.length,1);assert.equal(s.element('#record-form [type=submit]').disabled,true);
  s.pending.shift()({ok:false,json:async()=>({error:'Respuesta perdida'})});await p1;
  const p2=s.submit();assert.equal(s.calls[0].body.requestId,s.calls[1].body.requestId);assert.equal(s.calls[1].body.amount,100);
  s.pending.shift()({ok:true,json:async()=>({})});await p2;assert.equal(s.element('#record-form [type=submit]').disabled,false);assert.equal(s.element('#record-dialog').closed,1);console.log('PASS JS-02 pagos: envío único, reintento conserva clave, botón se rehabilita');
  vm.runInContext("currentUser={role:'Operaciones'}; data.clients=[{id:'CL-TEST',name:'Familia QA'}]; data.reservations=[{id:'RS-TEST',clientId:'CL-TEST'}]; var selectedView; showView=name=>{selectedView=name;};",s.ctx);
  s.element('#global-search').handlers.input({target:{value:'familia'}});assert.equal(vm.runInContext('selectedView',s.ctx),'reservations');console.log('PASS JS-03 búsqueda: ignora módulo no autorizado y encuentra reserva');
  s.ctx.Date=class extends Date { constructor(...args){super(...(args.length?args:['2026-12-02T02:00:00Z']));} };
  assert.equal(vm.runInContext('today()',s.ctx),'2026-12-01');console.log('PASS JS-04 fecha: usa Lima, no UTC');
  for(const [type,num,ok] of [['DNI','01234567',true],['DNI','1234567',false],['CE','012345678',true],['CE','12345678',false],['PASAPORTE','AB12345',true],['PASAPORTE','AB/123',false],['SIN_DOCUMENTO','',false],['OTRO','ABC123',false],['DNI','',false],['','12345678',false],['SIN_DOCUMENTO','12345678',false],['RUC','20552103816',true],['RUC','20123456789',false]])assert.equal(vm.runInContext(`validDocument(${JSON.stringify(type)},${JSON.stringify(num)})`,s.ctx),ok,type+' '+num);console.log('PASS JS-05 formatos de documentos');
})().catch(e=>{console.error(e);process.exitCode=1;});
