let data = {clients:[],deceased:[],services:[],reservations:[],pickups:[],payments:[],refunds:[],users:[],requests:[],resources:[],audit:[]};
let currentUser=null;
let currentType = '';
let editingId = null;
let savingRecord = false;
let paymentRequestId = null;
let changingRecord = false;
function newRequestId() { return Array.from(crypto.getRandomValues(new Uint8Array(8)), b => b.toString(16).padStart(2, '0')).join(''); }
const appShell = document.querySelector('#app-shell');
const dialog = document.querySelector('#record-dialog');
const form = document.querySelector('#record-form');
const fields = document.querySelector('#form-fields');
const toast = document.querySelector('#system-toast');

async function api(path,method='GET',body){const res=await fetch('/api/'+path,{method,headers:body===undefined?{}:{'Content-Type':'application/json'},body:body===undefined?undefined:JSON.stringify(body)});const obj=await res.json();if(!res.ok)throw new Error(obj.error||'No se pudo completar la operación');return obj;}
const permissions={Administrador:['clients','deceased','services','reservations','pickups','tracking','payments','users','requests'],Atención:['clients','deceased','services','reservations','pickups','tracking','payments','requests'],Operaciones:['services','reservations','pickups','tracking']};
function canWrite(type){return currentUser?.role==='Administrador'||currentUser?.role==='Atención'&&['client','deceased','reservation','pickup','payment'].includes(type)||currentUser?.role==='Operaciones'&&['service','pickup'].includes(type);}
function applyPermissions(){if(!currentUser)return;document.querySelectorAll('[data-view]').forEach(b=>b.hidden=b.dataset.view!=='dashboard'&&!permissions[currentUser.role].includes(b.dataset.view));document.querySelectorAll('[data-quick],[data-edit]').forEach(b=>b.hidden=!canWrite(b.dataset.quick||b.dataset.edit)||(b.dataset.quick==='service'&&currentUser.role==='Operaciones'));document.querySelectorAll('[data-cancel]').forEach(b=>b.hidden=!canWrite('reservation'));document.querySelectorAll('[data-refund]').forEach(b=>b.hidden=currentUser.role!=='Administrador');document.querySelectorAll('[data-status-for]').forEach(b=>b.disabled=currentUser.role==='Atención');document.querySelector('.sidebar-footer strong').textContent=currentUser.name;document.querySelector('.sidebar-footer small').textContent=currentUser.role;document.querySelector('.prototype-pill').textContent='PostgreSQL';document.querySelector('#view-dashboard h1').textContent='Bienvenido/a, '+currentUser.name.split(' ')[0];}
function applyState(result){data=result.data;currentUser=result.user;renderAll();applyPermissions();}
function enter(result){document.querySelector('#login-screen').hidden=true;appShell.hidden=false;applyState(result);showView('dashboard');}
document.querySelector('#login-form').addEventListener('submit',async e=>{e.preventDefault();const error=document.querySelector('#login-error');error.textContent='';try{enter(await api('login','POST',{email:document.querySelector('#login-email').value,password:document.querySelector('#login-password').value}));}catch(ex){error.textContent=ex.message;}});
document.querySelector('#logout').addEventListener('click',async()=>{try{await api('logout','POST',{});location.reload();}catch(e){showToast(e.message);}});
function byId(collection, id) { return data[collection].find(item => item.id === id); }
function today() { const parts = new Intl.DateTimeFormat('en-CA', {timeZone:'America/Lima',year:'numeric',month:'2-digit',day:'2-digit'}).formatToParts(new Date()); const part = type => parts.find(p => p.type === type).value; return `${part('year')}-${part('month')}-${part('day')}`; }
function money(value) { return new Intl.NumberFormat('es-PE', { style: 'currency', currency: 'PEN', maximumFractionDigits: 2 }).format(value || 0); }
function displayDate(value) { if (!value) return '—'; return new Intl.DateTimeFormat('es-PE', { day: '2-digit', month: 'short', year: 'numeric' }).format(new Date(`${value}T12:00:00`)); }
function slug(value) { return value.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/\s+/g, '-'); }
function nextId(prefix, list) { return `${prefix}-${String(list.length + 1).padStart(3, '0')}`; }
function escapeHtml(value = '') { return String(value).replace(/[&<>'"]/g, char => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', "'": '&#39;', '"': '&quot;' })[char]); }

document.querySelectorAll('[data-view]').forEach(button => button.addEventListener('click', () => showView(button.dataset.view)));
document.querySelectorAll('[data-jump]').forEach(button => button.addEventListener('click', () => showView(button.dataset.jump)));

function showView(name) {
 if(!currentUser||(name!=="dashboard"&&!permissions[currentUser.role].includes(name)))return;
  document.querySelectorAll('.view').forEach(view => view.classList.toggle('active', view.id === `view-${name}`));
  document.querySelectorAll('[data-view]').forEach(button => button.classList.toggle('active', button.dataset.view === name));
  document.querySelector('#sidebar').classList.remove('open');
  document.querySelector('#mobile-menu').setAttribute('aria-expanded', 'false');
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

document.querySelector('#mobile-menu').addEventListener('click', event => {
  const open = document.querySelector('#sidebar').classList.toggle('open');
  event.currentTarget.setAttribute('aria-expanded', String(open));
});

document.querySelectorAll('[data-quick]').forEach(button => button.addEventListener('click', () => openForm(button.dataset.quick)));
document.querySelector('.close-dialog').addEventListener('click', () => { if (!savingRecord) dialog.close(); });
document.querySelector('.close-action').addEventListener('click', () => { if (!savingRecord) dialog.close(); });
dialog.addEventListener('click', event => { if (event.target === dialog && !savingRecord) dialog.close(); });
dialog.addEventListener('cancel', event => { if (savingRecord) event.preventDefault(); });

const formConfig = {
  client: { title: 'Registrar cliente responsable', eyebrow: 'HU01 · Registro de cliente', collection: 'clients', prefix: 'CL', fields: [
    ['funnelStage', 'Etapa del embudo', ['Entrante', 'Interesado', 'Ofertado', 'Ganado', 'Perdido'], true],
    ['name', 'Nombres y apellidos', 'text', true, 'full'],
    ['documentType', 'Tipo de documento', ['DNI','CE','PASAPORTE','RUC'], true],
    ['document', 'Número de documento', 'text', true],
    ['documentCountry', 'País emisor del pasaporte', 'countries', false],
    ['phone', 'Teléfono internacional', 'tel', true],
    ['email', 'Correo electrónico', 'email', true],
    ['address', 'Dirección', 'text', true, 'full'],
    ['serviceId', 'Servicio a contratar', 'services', true, 'full'],
    ['source', '¿Cómo nos conoció?', ['Facebook', 'Instagram', 'TikTok', 'Google', 'Recomendación', 'Volante', 'Otro'], true],
    ['contactMethod', 'Forma de contacto', ['Llamada', 'WhatsApp', 'Correo', 'Presencial'], true],
    ['created', 'Fecha de registro', 'date', true],
    ['photo', 'Foto del cliente', 'file', false, 'full']
  ]},
  deceased: { title: 'Registrar persona fallecida', eyebrow: 'HU02 · Asociación familiar', collection: 'deceased', prefix: 'FA', fields: [
    ['documentType','Tipo de documento',['DNI','CE','PASAPORTE'],true,'full'], ['documentCountry','País emisor del pasaporte','countries',false,'full'], ['document','Número de documento','text',true,'full'], ['firstName','Primer nombre','text',true], ['firstSurname','Primer apellido','text',true], ['gender','Género',['Masculino','Femenino','Otro','No determinado'],true,'full'], ['birthDate','Fecha de nacimiento (si se conoce)','date',false], ['deathDate','Fecha de fallecimiento','date',true], ['deathPlace','Lugar de fallecimiento','text',false,'full'], ['clientId','Cliente responsable','clients',true,'full'], ['relationship','Parentesco o relación del responsable',['Cónyuge','Hijo/a','Padre/madre','Hermano/a','Otro familiar','Representante autorizado'],false], ['certificateReference','Referencia del certificado de defunción (opcional)','text',false]
  ]},
  service: { title: 'Registrar servicio funerario', eyebrow: 'HU04 · Catálogo de servicios', collection: 'services', prefix: 'SV', fields: [
    ['name', 'Nombre del servicio', 'text', true, 'full'], ['description', 'Descripción', 'textarea', true, 'full'], ['price', 'Precio', 'number', true], ['durationMinutes', 'Duración total en minutos', 'number', true], ['serviceKind','Tipo de servicio',['GENERAL','VELORIO','ENTIERRO','CREMACION','INTEGRAL'],true], ['resourceIds','Recursos necesarios (1 unidad de cada seleccionado)','resourceList',false,'full'], ['active', 'Servicio disponible', 'checkbox', false]
  ]},
  resource: {title:'Registrar recurso',eyebrow:'Capacidad y disponibilidad',collection:'resources',prefix:'RE',fields:[['name','Nombre del recurso o grupo','text',true,'full'],['kind','Tipo',['REUTILIZABLE','CONSUMIBLE'],true],['capacity','Capacidad total / unidades acumuladas','number',true],['bufferMinutes','Minutos de preparación después del servicio','number',true],['active','Recurso activo','checkbox',false]]},
  reservation: { title: 'Registrar reserva', eyebrow: 'HU07 · Contratación', collection: 'reservations', prefix: 'RS', fields: [
    ['clientId', 'Cliente responsable', 'clients', true], ['deceasedId', 'Persona fallecida', 'deceased', true], ['serviceId', 'Servicio', 'services', true, 'full'], ['date', 'Inicio del servicio: fecha', 'date', true], ['time', 'Inicio del servicio: hora', 'time', true], ['wakeStart','Inicio del velorio','datetime-local',false], ['wakeEnd','Fin del velorio','datetime-local',false], ['dispositionType','Destino final',['Entierro','Cremación'],false], ['dispositionAt','Fecha y hora del entierro o cremación','datetime-local',false]
  ]},
  pickup: { title: 'Registrar solicitud de recojo', eyebrow: 'Recojo y traslado del fallecido', collection: 'pickups', prefix: 'RC', fields: [
    ['deceasedId', 'Persona fallecida', 'deceased', true, 'full'],
    ['clientId', 'Cliente responsable', 'clients', true, 'full'],
    ['pickupAddress', 'Dirección de recojo', 'text', true, 'full'],
    ['destinationAddress', 'Dirección de destino', 'text', true, 'full'],
    ['date', 'Fecha de recojo', 'date', true],
    ['time', 'Hora de recojo', 'time', true],
    ['status', 'Estado', ['Solicitado', 'Programado', 'En traslado', 'Completado', 'Cancelado'], true],
    ['notes', 'Observaciones', 'textarea', false, 'full']
  ]},
  payment: { title: 'Registrar pago', eyebrow: 'HU10 · Control económico', collection: 'payments', prefix: 'PG', fields: [
    ['reservationId', 'Reserva asociada', 'reservations', true, 'full'], ['amount', 'Monto', 'number', true], ['method', 'Método de pago', ['Efectivo', 'Transferencia', 'Tarjeta'], true]
  ]},
  user: { title: 'Registrar usuario', eyebrow: 'HU16 · Acceso autorizado', collection: 'users', prefix: 'US', fields: [
    ['name', 'Nombre completo', 'text', true, 'full'], ['email', 'Correo', 'email', true, 'full'], ['role', 'Rol', ['Administrador', 'Atención', 'Operaciones'], true], ['active', 'Usuario activo', 'checkbox', false], ['password','Contraseña inicial / nueva (mínimo 12 caracteres)','password',false,'full']
  ]}
};

function openForm(type, id = null) {
 if(savingRecord || !canWrite(type))return;
  paymentRequestId = type === 'payment' ? newRequestId() : null;
  currentType = type;
  editingId = id;
  const config = formConfig[type];
  const current = id ? { ...byId(config.collection, id) } : {};

  if (['client','deceased'].includes(type)) current.documentType = ['DNI','CE','PASAPORTE','RUC'].includes(current.documentType) ? current.documentType : '';

  if (type === 'client' && !id) {
    current.funnelStage = 'Entrante';
    current.created = today();
  }

  if (type === 'pickup' && !id) {
    current.status = 'Solicitado';
    current.date = today();
  }

  document.querySelector('#dialog-title').textContent = id ? `Actualizar ${config.title.replace('Registrar ', '').toLowerCase()}` : config.title;
  document.querySelector('#dialog-eyebrow').textContent = id ? 'Actualizar información registrada' : config.eyebrow;
  document.querySelector('#form-message').textContent = '';
  fields.innerHTML = config.fields.map(([name, label, typeDef, required, className = '']) => fieldHtml(name, label, typeDef, required, className, current[name])).join('');

  if (type === 'client') {
    const funnelInput = form.querySelector('[name="funnelStage"]');
    const createdInput = form.querySelector('[name="created"]');

    if (funnelInput && !id) {
      funnelInput.value = 'Entrante';
      funnelInput.disabled = true;
    }

    if (createdInput) {
      createdInput.value = current.created || today();
      createdInput.readOnly = true;
    }

    prepareClientForm(current.photo || '');
  }

  if (type === 'pickup') {
    const deceasedSelect = form.querySelector('[name="deceasedId"]');
    const clientSelect = form.querySelector('[name="clientId"]');

    if (deceasedSelect && clientSelect) {
      const syncResponsible = () => {
        const deceased = byId('deceased', deceasedSelect.value);
        if (deceased) clientSelect.value = deceased.clientId;
      };

      deceasedSelect.addEventListener('change', syncResponsible);
      if (!id && deceasedSelect.value) syncResponsible();
    }
  }

  if(type==='service'&&!id){form.elements.durationMinutes.value=120;form.elements.serviceKind.value='GENERAL';}
  if(type==='service'&&currentUser.role==='Operaciones'){form.elements.price.readOnly=true;form.elements.durationMinutes.readOnly=true;form.elements.serviceKind.disabled=true;form.elements.resourceIds.disabled=true;}
  if(type==='resource'&&!id){form.elements.kind.value='REUTILIZABLE';form.elements.capacity.value=1;form.elements.bufferMinutes.value=0;}
  if(type==='resource'){const kind=form.elements.kind,buffer=form.elements.bufferMinutes;const sync=()=>{if(kind.value==='CONSUMIBLE')buffer.value=0;buffer.readOnly=kind.value==='CONSUMIBLE';};kind.addEventListener('change',sync);sync();}
  if(type==='reservation')preparePlanForm(current);
  if(type==='user'&&!id)form.elements.password.required=true;
  if(type==='reservation'){const c=form.elements.clientId,f=form.elements.deceasedId;const sync=()=>{const v=f.value;f.innerHTML='<option value="">Selecciona</option>'+data.deceased.filter(x=>x.clientId===c.value).map(x=>`<option value="${x.id}" ${x.id===v?'selected':''}>${escapeHtml(x.name)}</option>`).join('');};c.addEventListener('change',sync);sync();}
  if (type === 'client') prepareDocumentForm(current);
  if (type === 'deceased') prepareDeceasedForm(current);
  if (['reservation','pickup'].includes(type)) {
    const d=form.elements.date; d.min=current.date && current.date<today()?current.date:today();
  }
  dialog.showModal();
}

const DOCUMENT_LABELS={DNI:'DNI',CE:'Carné de extranjería (C.E.)',PASAPORTE:'Pasaporte',RUC:'RUC (empresa o contribuyente)',LEGADO:'Documento anterior sin clasificar'};
function validDocument(type, value) {
  const n=String(value||'').trim().toUpperCase();
  if(type==='DNI')return /^\d{8}$/.test(n)&&!/^0+$/.test(n);
  if(type==='CE')return /^\d{9}$/.test(n)&&!/^0+$/.test(n);
  if(type==='PASAPORTE')return /^[A-Z0-9]{1,20}$/.test(n)&&!/^0+$/.test(n);
  if(type==='RUC')return /^(10|15|16|17|20)\d{9}$/.test(n)&&(11-[5,4,3,2,7,6,5,4,3,2].reduce((s,w,i)=>s+w*Number(n[i]),0)%11)%10===Number(n[10]);
  return false;
}
function prepareDocumentForm(current) {
  const type=form.elements.documentType, number=form.elements.document, name=form.elements.name,country=form.elements.documentCountry;
  const nameLabel=name.closest('label'); const nameText=nameLabel.firstChild;
  const note=document.createElement('small');note.className='field-help';note.setAttribute('aria-live','polite');
  const button=document.createElement('button');button.type='button';button.className='action-button';button.textContent='Consultar documento';
  number.closest('label').append(button,note);
  let sequence=0,busy=false,lastAutoName=null;
  const clearAuto=()=>{if(lastAutoName!==null&&name.value===lastAutoName)name.value='';lastAutoName=null;};
  const sync=()=>{
    sequence++;busy=false;const t=type.value;
    number.readOnly=false;number.required=true;country.closest('label').hidden=t!=='PASAPORTE';country.disabled=t!=='PASAPORTE';country.required=t==='PASAPORTE';if(t!=='PASAPORTE')country.value='';
    number.maxLength=({DNI:8,CE:9,RUC:11})[t]||20;
    number.inputMode=['DNI','CE','RUC'].includes(t)?'numeric':'text';
    number.placeholder=({DNI:'8 dígitos',CE:'9 dígitos',RUC:'11 dígitos',PASAPORTE:'Letras y números'})[t]||'';
    number.setCustomValidity(''); button.disabled=!['DNI','CE','RUC'].includes(t);
    button.hidden=button.disabled;
    if(nameText&&nameText.nodeType===3)nameText.textContent=t==='RUC'?'Razón social':'Nombres y apellidos';
    note.textContent=button.hidden?(t?'Registro manual.':'Selecciona el tipo de documento.'):'Presiona Enter o Consultar para completar el nombre. También puedes registrarlo manualmente.';
  };
  type.addEventListener('change',()=>{clearAuto();if(current.documentType||!current.document)number.value='';sync();});
  number.addEventListener('input',()=>{clearAuto();sequence++;busy=false;number.setCustomValidity('');button.disabled=!['DNI','CE','RUC'].includes(type.value);});
  const lookup=async()=>{
    const t=type.value,n=number.value.trim().toUpperCase();if(busy||!['DNI','CE','RUC'].includes(t))return;
    if(!validDocument(t,n)){number.setCustomValidity('Revisa el número de documento.');number.reportValidity();return;}
    number.setCustomValidity(''); const seq=++sequence, previous=name.value;busy=true;button.disabled=true;note.textContent='Consultando…';
    try{
      const result=await api('documents/lookup','POST',{documentType:t,document:n});
      if(seq!==sequence||!dialog.open||!number.isConnected||type.value!==t||number.value.trim().toUpperCase()!==n)return;
      if(name.value===previous&&(!previous.trim()||previous===result.name||confirm('¿Reemplazar el nombre escrito por el resultado de la consulta?'))){name.value=result.name;lastAutoName=result.name;}
      note.textContent='Consulta recibida. Confirma los datos antes de guardar.';
    }catch(e){if(seq===sequence&&number.isConnected)note.textContent=e.message+' Puedes continuar manualmente.';}
    finally{if(seq===sequence){busy=false;button.disabled=false;}}
  };
  button.addEventListener('click',lookup);
  number.addEventListener('keydown',event=>{if(event.key==='Enter'){event.preventDefault();lookup();}});
  sync();
}


// HU02: las reglas y el estado de consulta son exclusivos de personas fallecidas.
const DECEASED_PASSPORT_FORMATS={"AD":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"AE":[],"AF":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"AG":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"AI":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"AL":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"AM":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"AO":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"AQ":[],"AR":[["[A-Z]","[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"AS":[],"AT":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"AU":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"AW":[],"AX":[],"AZ":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"BA":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"BB":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"BD":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"BE":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"BF":[],"BG":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"BH":[],"BI":[],"BJ":[],"BL":[],"BM":[],"BN":[],"BO":[["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"],["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"],["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"],["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"]],"BQ":[],"BR":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"BS":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"BT":[],"BV":[],"BW":[],"BY":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"BZ":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"CA":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[A-Z]","[A-Z]"]],"CC":[],"CD":[],"CF":[],"CG":[],"CH":[["[A-Z]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"]],"CI":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"CK":[],"CL":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9K]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9K]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9K]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9K]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9K]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9K]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9K]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9K]"]],"CM":[["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"]],"CN":[["[GDSP]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[DSP]","E","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["E","[A-HJ-NP-Z0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"CO":[["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"],["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"]],"CR":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"CU":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"CV":[],"CW":[],"CX":[],"CY":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"CZ":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"DE":[["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"],["[AB]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"DJ":[],"DK":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"DM":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"DO":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"DZ":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"EC":[["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"]],"EE":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"EG":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"EH":[],"ER":[],"ES":[["[A-Z0-9]","[A-Z0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"ET":[["E","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["E","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["E","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["E","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"FI":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"FJ":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"FK":[],"FM":[],"FO":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"FR":[["[0-9]","[0-9]","[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"GA":[],"GB":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"GD":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"GE":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[A-Z0-9]"],["[0-9]","[0-9]","[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"GF":[],"GG":[],"GH":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"GI":[],"GL":[],"GM":[],"GN":[["[A-Z0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"GP":[],"GQ":[],"GR":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"GS":[],"GT":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"GU":[],"GW":[],"GY":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"HK":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[A-Z0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[A-Z0-9]","[A-Z0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[A-Z0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[A-Z0-9]","[A-Z0-9]"]],"HM":[],"HN":[],"HR":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"HT":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"HU":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"ID":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"IE":[["[A-Z0-9]","[A-Z0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"IL":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"IM":[],"IN":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"IO":[],"IQ":[],"IR":[],"IS":[["A","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"IT":[["[A-Z0-9]","[A-Z0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"JE":[],"JM":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"JO":[],"JP":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"KE":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"KG":[],"KH":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"KI":[],"KM":[],"KN":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"KP":[],"KR":[["[MSROD]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[MSROD]","[0-9]","[0-9]","[0-9]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]"]],"KW":[],"KY":[],"KZ":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"LA":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"LB":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"LC":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"LI":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"LK":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"LR":[],"LS":[],"LT":[["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"]],"LU":[["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"],["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"]],"LV":[["[A-Z0-9]","[A-Z0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"LY":[],"MA":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"MC":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"MD":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"ME":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"MF":[],"MG":[],"MH":[],"MK":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"ML":[],"MM":[],"MN":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"MO":[],"MP":[],"MQ":[],"MR":[],"MS":[],"MT":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"MU":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"MV":[],"MW":[],"MX":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"MY":[["[AHK]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"MZ":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"NA":[],"NC":[],"NE":[],"NF":[],"NG":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"NI":[],"NL":[["[A-Z]","[A-Z]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[0-9]"]],"NO":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"],["[A-Z]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"]],"NP":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"NR":[],"NU":[],"NZ":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"OM":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"PA":[],"PE":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"PF":[],"PG":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"PH":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[A-Z]"]],"PK":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"PL":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"PM":[],"PN":[],"PR":[],"PS":[],"PT":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"PW":[],"PY":[["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"],["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"],["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"],["[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]","[A-Z0-9]"]],"QA":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"RE":[],"RO":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"RS":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"RU":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"RW":[],"SA":[],"SB":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"SC":[],"SD":[],"SE":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"SG":[["[EK]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[A-Z]"]],"SH":[],"SI":[["P","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"SJ":[],"SK":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"SL":[],"SM":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"SN":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"SO":[],"SR":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"SS":[],"ST":[],"SV":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"SX":[],"SY":[],"SZ":[],"TC":[],"TD":[],"TF":[],"TG":[],"TH":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"TJ":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"TK":[],"TL":[],"TM":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"TN":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"TO":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"TR":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"TT":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"TV":[],"TW":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"TZ":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"UA":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"UG":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"UM":[],"US":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"UY":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[A-Z]","[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"UZ":[],"VA":[],"VC":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"VE":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"VG":[],"VI":[],"VN":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"VU":[],"WF":[],"WS":[["T","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"YE":[["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"YT":[],"ZA":[["[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"],["[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"ZM":[["[A-Z]","[A-Z]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]","[0-9]"]],"ZW":[]};
function deceasedDocumentRule(type,country){
  if(type==='DNI')return {max:8,pattern:/^\d{8}$/,prefix:/^\d{0,8}$/,hint:'8 dígitos',numeric:true};
  if(type==='CE')return {max:9,pattern:/^\d{9}$/,prefix:/^\d{0,9}$/,hint:'9 dígitos',numeric:true};
  const formats=DECEASED_PASSPORT_FORMATS[country]||[];
  if(!formats.length)return {max:20,pattern:/^[A-Z0-9]{1,20}$/,prefix:/^[A-Z0-9]{0,20}$/,hint:'Formato nacional pendiente de verificar: cotejar documento original.',numeric:false,verified:false};
  const complete=formats.map(f=>f.join(''));
  const prefixes=[...new Set(formats.flatMap(f=>f.map((_,i)=>f.slice(0,i+1).join(''))))];
  const hint=fmt=>fmt.map(c=>c==='[0-9]'?'9':c==='[A-Z]'?'A':c==='[A-Z0-9]'?'X':c).join('');
  return {max:Math.max(...formats.map(f=>f.length)),pattern:new RegExp('^(?:'+complete.join('|')+')$'),prefix:new RegExp('^(?:'+prefixes.join('|')+')?$'),hint:'Formatos de referencia: '+[...new Set(formats.map(hint))].join(' / ')+' (A=letra, 9=dígito, X=alfanumérico)',numeric:formats.every(f=>f.every(c=>c==='[0-9]')),verified:false};
}
function earliestBirth(death){const [y,m,d]=death.split('-').map(Number);const year=y-130;const last=new Date(Date.UTC(year,m,0)).getUTCDate();return `${String(year).padStart(4,'0')}-${String(m).padStart(2,'0')}-${String(Math.min(d,last)).padStart(2,'0')}`;}
function validateDeceased(fd){
 const t=fd.get('documentType'),c=fd.get('documentCountry'),n=String(fd.get('document')||'');
 if(t==='PASAPORTE'&&!c)return 'Selecciona el país emisor del pasaporte.';
 if(!deceasedDocumentRule(t,c).pattern.test(n)||/^0+$/.test(n))return 'Número de documento inválido para el formato seleccionado.';
 if(!['VERIFICADO','NO_ENCONTRADO','NO_DISPONIBLE','PASAPORTE_MANUAL','LEGADO'].includes(fd.get('identityStatus')))return 'Consulta primero el documento o completa la validación manual.';
 if(![fd.get('firstName'),fd.get('firstSurname')].every(x=>typeof x==='string'&&x.trim().length<=40&&/^[\p{L}\p{M}]+(?:[ .’'\-][\p{L}\p{M}]+)*$/u.test(x.trim())))return 'Ingresa un primer nombre y primer apellido válidos.';
 const death=fd.get('deathDate'),birth=fd.get('birthDate');if(!death||death>today())return 'La fecha de fallecimiento no puede ser futura.';
 if(birth&&(birth>death||birth<earliestBirth(death)))return 'La fecha de nacimiento debe estar entre el fallecimiento y 130 años antes.';
 return null;
}
function prepareDeceasedForm(current){
 const f=form.elements,t=f.documentType,c=f.documentCountry,n=f.document,first=f.firstName,last=f.firstSurname;
 const status=document.createElement('input');status.type='hidden';status.name='identityStatus';fields.append(status);
 const btn=document.createElement('button');btn.type='button';btn.className='action-button';btn.textContent='Consultar documento';
 const manual=document.createElement('button');manual.type='button';manual.className='action-button';manual.textContent='Registrar sin verificación externa';manual.hidden=true;
 const note=document.createElement('small');note.className='field-help';note.setAttribute('aria-live','polite');n.closest('label').append(btn,manual,note);
 let sequence=0,busy=false;
 const identity=(state,locked=false)=>{status.value=state;first.readOnly=last.readOnly=locked||!state;first.required=last.required=true;};
 const clear=()=>{sequence++;busy=false;first.value=last.value='';identity('');manual.hidden=true;};
 const sync=()=>{const passport=t.value==='PASAPORTE',ready=!!t.value&&(!passport||!!c.value),rule=deceasedDocumentRule(t.value,c.value);c.closest('label').hidden=!passport;c.disabled=!passport;c.required=passport;if(!passport)c.value='';n.disabled=!ready;n.maxLength=rule.max;n.inputMode=rule.numeric?'numeric':'text';n.placeholder=ready?rule.hint:'Selecciona primero el tipo de documento y país si corresponde';btn.hidden=passport||!ready;btn.disabled=busy||status.value==='VERIFICADO'||!rule.pattern.test(n.value)||/^0+$/.test(n.value);n.setCustomValidity('');if(!status.value){note.textContent=!ready?'Selecciona el tipo de documento'+(passport?' y el país.':'.'):passport?rule.hint:'Consulta el documento para habilitar los nombres.';} };
 const passportReady=()=>{if(t.value==='PASAPORTE'&&c.value&&deceasedDocumentRule(t.value,c.value).pattern.test(n.value)&&!/^0+$/.test(n.value)){identity('PASAPORTE_MANUAL');note.textContent=(DECEASED_PASSPORT_FORMATS[c.value]?.length?'Formato de referencia aceptado.':'Formato nacional no verificado.')+' Sin consulta externa: coteja el documento original.';}};
 t.addEventListener('change',()=>{clear();n.value='';c.value='';sync();});c.addEventListener('change',()=>{clear();n.value='';sync();});
 n.addEventListener('beforeinput',e=>{
   if(!e.inputType?.startsWith('insert') || e.isComposing || e.data===null)return;
   const rule=deceasedDocumentRule(t.value,c.value);
   const start=n.selectionStart??n.value.length;
   const end=n.selectionEnd??start;
   const next=(n.value.slice(0,start)+e.data+n.value.slice(end)).toUpperCase();
   if(!rule.prefix.test(next))e.preventDefault();
 });
 n.addEventListener('input',()=>{
   const rule=deceasedDocumentRule(t.value,c.value);
   let clean='';
   for(const ch of n.value.toUpperCase()){
     if(rule.prefix.test(clean+ch))clean+=ch;
   }
   n.value=clean;
   clear();
   sync();
   passportReady();
 });
 for(const input of [first,last])input.addEventListener('input',()=>{input.value=input.value.replace(/[^\p{L}\p{M} .’'\-]/gu,'').slice(0,40);});
 const lookup=async()=>{if(btn.hidden||btn.disabled)return;clear();const seq=++sequence;busy=true;sync();note.textContent='Consultando entidad…';const number=n.value,type=t.value;
  try{const res=await fetch('/api/documents/lookup',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({documentType:type,document:number,scope:'deceased'})});const result=await res.json();if(seq!==sequence||!n.isConnected||!dialog.open)return;
   if(res.ok){first.value=result.firstName;last.value=result.firstSurname;identity('VERIFICADO',true);note.textContent='Identidad encontrada. Nombre y apellido bloqueados.';}
   else if(res.status===404){identity('NO_ENCONTRADO');note.textContent='Documento no encontrado. Completa los datos manualmente.';}
   else if(res.status===503){note.textContent='Consulta no disponible. Reintenta o registra sin verificación externa.';manual.hidden=false;}
   else{note.textContent=result.error||'No se pudo consultar. Reintenta.';}
  }catch{if(seq===sequence&&n.isConnected)note.textContent='Error de conexión. Reintenta la consulta.';}
  finally{if(seq===sequence&&n.isConnected){busy=false;btn.disabled=status.value==='VERIFICADO';}}
 };
 btn.addEventListener('click',lookup);manual.addEventListener('click',()=>{identity('NO_DISPONIBLE');manual.hidden=true;note.textContent='Registro manual: identidad no verificada por la entidad.';});n.addEventListener('keydown',e=>{if(e.key==='Enter'&&!btn.hidden){e.preventDefault();lookup();}});
 if(current.documentType&&current.document){const words=(current.name||'').trim().split(/\s+/);first.value=current.firstName||words[0]||'';last.value=current.firstSurname||'';identity(current.identityStatus==='VERIFICADO'?'VERIFICADO':current.identityStatus||'LEGADO',current.identityStatus==='VERIFICADO');}
 else identity('');sync();if(status.value==='VERIFICADO')note.textContent='Identidad verificada. Nombre y apellido bloqueados.';else if(status.value==='LEGADO')note.textContent='Registro anterior: confirma el primer apellido con el documento original.';
 const d=f.deathDate,b=f.birthDate;d.value=current.deathDate||today();d.max=today();d.min=current.deathDate&&current.deathDate<'1900-01-01'?current.deathDate:'1900-01-01';const dates=()=>{b.max=d.value||today();b.min=earliestBirth(b.max);};d.addEventListener('input',dates);dates();
 const place=f.deathPlace;const map=document.createElement('div');map.className='full';place.closest('label').after(map);
 map.innerHTML='<div class="deceased-location"><label>Latitud (opcional)<input name="deathLatitude" type="number" min="-90" max="90" step="0.000001" placeholder="-8.111000"></label><label>Longitud (opcional)<input name="deathLongitude" type="number" min="-180" max="180" step="0.000001" placeholder="-79.028000"></label></div><div class="deceased-location-actions"><button type="button" class="action-button" data-current-location>Usar mi ubicación actual</button><a target="_blank" rel="noopener noreferrer" data-death-map hidden>Abrir en Google Maps</a></div><small class="field-help" data-location-note>Usa el GPS solo si estás en el lugar del fallecimiento. También puedes escribir la dirección o pegar coordenadas del mapa.</small>';
 const lat=f.deathLatitude,lon=f.deathLongitude,link=map.querySelector('[data-death-map]'),locNote=map.querySelector('[data-location-note]');lat.value=current.deathLatitude??'';lon.value=current.deathLongitude??'';
 const preview=document.createElement('div');
 preview.className='client-map full';
 map.before(preview);
 let mapTimer;
 const refresh=()=>{const q=lat.value&&lon.value?`${lat.value},${lon.value}`:place.value.trim();clearTimeout(mapTimer);
 mapTimer=setTimeout(()=>{
   if(preview.isConnected){
     updateClientMap(q);
     const iframe=preview.querySelector('iframe');
     if(iframe)iframe.title='Mapa del lugar de fallecimiento';
   }
 },450);
 link.hidden=!q;link.href='https://www.google.com/maps/search/?api=1&query='+encodeURIComponent(q);lat.setCustomValidity(!!lat.value!==!!lon.value?'Completa ambas coordenadas.':'');lon.setCustomValidity(!!lat.value!==!!lon.value?'Completa ambas coordenadas.':'');};
 [lat,lon].forEach(x=>x.addEventListener('input',refresh));place.addEventListener('input',()=>{lat.value=lon.value='';refresh();});refresh();
 map.querySelector('[data-current-location]').addEventListener('click',()=>{if(!navigator.geolocation){locNote.textContent='GPS no disponible; escribe la dirección o coordenadas.';return;}if(!confirm('¿Estás físicamente en el lugar del fallecimiento?'))return;locNote.textContent='Obteniendo ubicación…';navigator.geolocation.getCurrentPosition(pos=>{if(!lat.isConnected||!dialog.open)return;lat.value=pos.coords.latitude.toFixed(6);lon.value=pos.coords.longitude.toFixed(6);locNote.textContent='Coordenadas obtenidas. Verifica la ubicación en el mapa.';refresh();},()=>{if(lat.isConnected)locNote.textContent='No se pudo obtener el GPS. Escribe la dirección o coordenadas.';},{enableHighAccuracy:true,timeout:10000,maximumAge:0});});
}

const COUNTRY_CODES=['AD','AE','AF','AG','AI','AL','AM','AO','AQ','AR','AS','AT','AU','AW','AX','AZ','BA','BB','BD','BE','BF','BG','BH','BI','BJ','BL','BM','BN','BO','BQ','BR','BS','BT','BV','BW','BY','BZ','CA','CC','CD','CF','CG','CH','CI','CK','CL','CM','CN','CO','CR','CU','CV','CW','CX','CY','CZ','DE','DJ','DK','DM','DO','DZ','EC','EE','EG','EH','ER','ES','ET','FI','FJ','FK','FM','FO','FR','GA','GB','GD','GE','GF','GG','GH','GI','GL','GM','GN','GP','GQ','GR','GS','GT','GU','GW','GY','HK','HM','HN','HR','HT','HU','ID','IE','IL','IM','IN','IO','IQ','IR','IS','IT','JE','JM','JO','JP','KE','KG','KH','KI','KM','KN','KP','KR','KW','KY','KZ','LA','LB','LC','LI','LK','LR','LS','LT','LU','LV','LY','MA','MC','MD','ME','MF','MG','MH','MK','ML','MM','MN','MO','MP','MQ','MR','MS','MT','MU','MV','MW','MX','MY','MZ','NA','NC','NE','NF','NG','NI','NL','NO','NP','NR','NU','NZ','OM','PA','PE','PF','PG','PH','PK','PL','PM','PN','PR','PS','PT','PW','PY','QA','RE','RO','RS','RU','RW','SA','SB','SC','SD','SE','SG','SH','SI','SJ','SK','SL','SM','SN','SO','SR','SS','ST','SV','SX','SY','SZ','TC','TD','TF','TG','TH','TJ','TK','TL','TM','TN','TO','TR','TT','TV','TW','TZ','UA','UG','UM','US','UY','UZ','VA','VC','VE','VG','VI','VN','VU','WF','WS','YE','YT','ZA','ZM','ZW'];
function preparePlanForm(current){
 const f=form.elements,service=f.serviceId,controls=[f.wakeStart,f.wakeEnd,f.dispositionType,f.dispositionAt];
 const sync=()=>{const selected=byId('services',service.value),kind=editingId&&current.serviceId===service.value?current.serviceKind:selected?.serviceKind;const wake=['VELORIO','INTEGRAL'].includes(kind),final=['ENTIERRO','CREMACION','INTEGRAL'].includes(kind);f.wakeStart.required=wake;f.wakeEnd.required=wake;f.dispositionType.required=final;f.dispositionAt.required=final||!!f.dispositionType.value;if(kind==='ENTIERRO')f.dispositionType.value='Entierro';if(kind==='CREMACION')f.dispositionType.value='Cremación';const show=!!kind||controls.some(x=>x.value);controls.forEach(x=>x.closest('label').hidden=!show);};
 service.addEventListener('change',sync);f.dispositionType.addEventListener('change',sync);sync();
}
function fieldHtml(name, label, typeDef, required, className, value) {
  const req = required ? 'required' : '';

  if(typeDef==='countries'){const names=new Intl.DisplayNames(['es'],{type:'region'});const options=COUNTRY_CODES.map(code=>[code,names.of(code)]).sort((x,y)=>x[1].localeCompare(y[1],'es'));return `<label class="${className}">${label}<select name="${name}" ${req}><option value="">Selecciona país</option>${options.map(([code,n])=>`<option value="${code}" ${code===value?'selected':''}>${escapeHtml(n)}</option>`).join('')}</select></label>`;}
  if(typeDef==='resourceList'){const selected=Array.isArray(value)?value:[];return `<label class="${className}">${label}<select multiple name="${name}" size="4">${(data.resources||[]).filter(x=>x.active||selected.includes(x.id)).map(x=>`<option value="${escapeHtml(x.id)}" ${selected.includes(x.id)?'selected':''}>${escapeHtml(x.name)} · ${x.kind==='CONSUMIBLE'?'Stock libre '+x.available:'Capacidad '+x.capacity}</option>`).join('')}</select><small class="field-help">Ctrl + clic para varios. Crea recursos en el catálogo primero. Sin selección: exclusividad por servicio, no inventario.</small></label>`;}
  if (typeDef === 'textarea') {
    return `<label class="${className}">${label}<textarea name="${name}" rows="3" maxlength="500" ${req}>${escapeHtml(value || '')}</textarea></label>`;
  }

  if (typeDef === 'checkbox') {
    return `<label class="check ${className}"><input name="${name}" type="checkbox" ${value !== false ? 'checked' : ''}/> ${label}</label>`;
  }

  if (typeDef === 'file') {
    return `<label class="${className}">${label}<input name="${name}" type="file" accept="image/png,image/jpeg,image/webp" ${req}/><small class="field-help">JPG, PNG o WEBP. Máximo 1 MB.</small><div class="photo-preview" data-photo-preview>${value ? `<img src="${value}" alt="Foto registrada del cliente"/>` : '<span>Sin foto seleccionada</span>'}</div></label>`;
  }

  if (Array.isArray(typeDef)) {
    return `<label class="${className}">${label}<select name="${name}" ${req}><option value="">Selecciona</option>${typeDef.map(item => `<option value="${escapeHtml(item)}" ${item === value ? 'selected' : ''}>${escapeHtml(name==='documentType'?DOCUMENT_LABELS[item]:item)}</option>`).join('')}</select></label>`;
  }

  if (data[typeDef]) {
    const options = data[typeDef]
      .filter(item => (item.active !== false || item.id===value) && item.status !== 'Cancelada')
      .map(item => `<option value="${item.id}" ${item.id === value ? 'selected' : ''}>${escapeHtml(item.name || item.id)}</option>`)
      .join('');
    return `<label class="${className}">${label}<select name="${name}" ${req}><option value="">Selecciona</option>${options}</select></label>`;
  }

  let extra = '';
  if (typeDef === 'number') extra = name==='durationMinutes'?'min="15" max="10080" step="1"':name==='capacity'?'min="0" max="100000" step="1"':name==='bufferMinutes'?'min="0" max="1440" step="1"':'min="0.01" max="99999999.99" step="0.01"';
  if (typeDef === 'tel') extra = 'placeholder="+51987654321" pattern="^\\+[1-9][0-9]{7,14}$"';
  if (typeDef === 'email') extra = 'placeholder="cliente@correo.com"';
  const limits={name:150,firstName:40,firstSurname:40,email:150,phone:20,address:250,pickupAddress:250,destinationAddress:250,deathPlace:250,certificateReference:80,document:20,password:128};
  if(limits[name])extra+=` maxlength="${limits[name]}"`;

  return `<label class="${className}">${label}<input name="${name}" type="${typeDef}" value="${escapeHtml(value ?? '')}" ${req} ${extra}/></label>`;
}

function prepareClientForm(existingPhoto = '') {
  const addressInput = form.querySelector('[name="address"]');
  const photoInput = form.querySelector('[name="photo"]');
  const photoPreview = form.querySelector('[data-photo-preview]');

  if (addressInput) {
    const mapContainer = document.createElement('div');
    mapContainer.className = 'client-map full';
    addressInput.closest('label').insertAdjacentElement('afterend', mapContainer);

    let timeout;
    const refreshMap = () => {
      clearTimeout(timeout);
      timeout = setTimeout(() => updateClientMap(addressInput.value), 450);
    };

    addressInput.addEventListener('input', refreshMap);
    updateClientMap(addressInput.value);
  }

  if (photoInput && photoPreview) {
    photoInput.addEventListener('change', () => {
      const file = photoInput.files?.[0];
      if (!file) {
        photoPreview.innerHTML = existingPhoto ? `<img src="${existingPhoto}" alt="Foto registrada del cliente"/>` : '<span>Sin foto seleccionada</span>';
        return;
      }

      if (!file.type.startsWith('image/')) {
        photoPreview.innerHTML = '<span>El archivo seleccionado no es una imagen.</span>';
        return;
      }

      const previewUrl = URL.createObjectURL(file);
      photoPreview.innerHTML = `<img src="${previewUrl}" alt="Vista previa de la foto del cliente"/>`;
      photoPreview.querySelector('img').addEventListener('load', () => URL.revokeObjectURL(previewUrl), { once: true });
    });
  }
}

function updateClientMap(address) {
  const container = form.querySelector('.client-map');
  if (!container) return;

  const cleanAddress = address.trim();
  if (!cleanAddress) {
    container.innerHTML = '<span class="map-placeholder">Ingresa una dirección para visualizarla automáticamente en el mapa.</span>';
    return;
  }

  const mapAddress = encodeURIComponent(cleanAddress);
  container.innerHTML = `<div class="map-label">Ubicación de la dirección</div><iframe title="Mapa de la dirección del cliente" loading="lazy" referrerpolicy="no-referrer-when-downgrade" src="https://maps.google.com/maps?q=${mapAddress}&output=embed"></iframe>`;
}

function validateClient(formData) {
  const name = String(formData.get('name') || '').trim();
  const phone = String(formData.get('phone') || '').trim();
  const email = String(formData.get('email') || '').trim();
  const address = String(formData.get('address') || '').trim();
  const serviceId = String(formData.get('serviceId') || '').trim();
  const source = String(formData.get('source') || '').trim();
  const contactMethod = String(formData.get('contactMethod') || '').trim();

  if (formData.get('documentType')!=='RUC' && name.split(/\s+/).filter(Boolean).length < 2) return 'Ingresa al menos un nombre y un apellido.';
  if (!/^\+[1-9][0-9]{7,14}$/.test(phone)) return 'El teléfono debe usar formato internacional, por ejemplo +51987654321.';
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) return 'Ingresa un correo electrónico válido.';
  if (!address) return 'La dirección es obligatoria.';
  if (!serviceId) return 'Selecciona el servicio a contratar.';
  if (!source) return 'Indica cómo conoció la funeraria.';
  if (!contactMethod) return 'Selecciona la forma de contacto.';
  return null;
}

function validateService(formData) {
  const price = Number(formData.get('price'));
  if (!Number.isFinite(price) || price <= 0) return 'El precio debe ser mayor que S/ 0.00.';
  return null;
}

function validatePickup(formData) {
  const deceasedId = String(formData.get('deceasedId') || '').trim();
  const clientId = String(formData.get('clientId') || '').trim();
  const pickupAddress = String(formData.get('pickupAddress') || '').trim();
  const destinationAddress = String(formData.get('destinationAddress') || '').trim();
  const date = String(formData.get('date') || '').trim();
  const time = String(formData.get('time') || '').trim();

  if (!deceasedId) return 'Selecciona la persona fallecida.';
  if (!clientId) return 'Selecciona el cliente responsable.';
  const deceased = byId('deceased', deceasedId);
  if (deceased && deceased.clientId !== clientId) return 'El cliente responsable no corresponde a la persona fallecida seleccionada.';
  if (!pickupAddress) return 'Ingresa la dirección de recojo.';
  if (!destinationAddress) return 'Ingresa la dirección de destino.';
  if (!date || !time) return 'Indica la fecha y hora del recojo.';
  return null;
}

function fileToBase64(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(reader.result);
    reader.onerror = () => reject(new Error('No se pudo leer la imagen.'));
    reader.readAsDataURL(file);
  });
}

form.addEventListener('submit', async event => {
  event.preventDefault();
  if (savingRecord) return;
  savingRecord = true;
  const btn = form.querySelector('[type=submit]');
  btn.disabled = true;
  try {
  const config = formConfig[currentType];
  const formData = new FormData(form);

  if (currentType === 'client' && !editingId) {
    formData.set('funnelStage', 'Entrante');
    formData.set('created', today());
  }

  if(['client','deceased'].includes(currentType)){const type=formData.get('documentType'),n=String(formData.get('document')||'').trim().toUpperCase(); if(!validDocument(type,n)){document.querySelector('#form-message').textContent='Revisa el tipo y número de documento.';return;} formData.set('document',n);}
  if(currentType==='deceased'){const error=validateDeceased(formData);if(error){document.querySelector('#form-message').textContent=error;return;}}
  if(currentType==='reservation'){const start=formData.get('wakeStart'),end=formData.get('wakeEnd'),final=formData.get('dispositionAt');if((!!start!==!!end)||(start&&end<=start)||(end&&final&&final<end)){document.querySelector('#form-message').textContent='Revisa la secuencia de fechas del velorio y destino final.';return;}}
  const validationError = currentType === 'client'
    ? validateClient(formData)
    : currentType === 'service'
      ? validateService(formData)
      : currentType === 'pickup'
        ? validatePickup(formData)
        : null;

  if (validationError) {
    document.querySelector('#form-message').textContent = validationError;
    return;
  }

  const record = editingId
    ? { ...byId(config.collection, editingId) }
    : { id: createId(currentType, config), created: today() };

  for (const [name, , typeDef] of config.fields) {
    if (typeDef === 'checkbox') {
      record[name] = form.querySelector(`[name="${name}"]`).checked;
      continue;
    }
    if (typeDef === 'file') continue;
    if(typeDef==='resourceList'){record[name]=Array.from(form.elements[name].selectedOptions,x=>x.value);continue;}
    if(name==='serviceKind'&&form.elements[name].disabled)continue;

    let value = formData.get(name);
    if (typeDef === 'number') value = Number(value);
    if (typeof value === 'string') value = value.trim();
    record[name] = name==='documentCountry'&&!value?'':value;
  }

  if (currentType === 'client') {
    if (!editingId) {
      record.funnelStage = 'Entrante';
      record.created = today();
    }

    const photoInput = form.querySelector('[name="photo"]');
    const file = photoInput?.files?.[0];

    if (file) {
      if (!file.type.startsWith('image/')) {
        document.querySelector('#form-message').textContent = 'La foto seleccionada no es una imagen válida.';
        return;
      }
      if (file.size > 1024 * 1024) {
        document.querySelector('#form-message').textContent = 'La fotografía no debe superar 1 MB.';
        return;
      }

      try {
        record.photo = await fileToBase64(file);
      } catch {
        document.querySelector('#form-message').textContent = 'No se pudo procesar la fotografía.';
        return;
      }
    }
  }

  if(currentType==='deceased'){record.name=record.firstName+' '+record.firstSurname;record.deathLatitude=form.elements.deathLatitude.value||null;record.deathLongitude=form.elements.deathLongitude.value||null;record.identityStatus=form.elements.identityStatus.value;}

  // El mapa original solo guarda la direccion; conservar coordenadas previas si la direccion no cambia.
  for(const key of ["latitude","longitude","pickupLatitude","pickupLongitude","destinationLatitude","destinationLongitude"]) delete record[key];
  if (currentType === 'payment') record.requestId = paymentRequestId;
  applyState(await api(config.collection+(editingId?'/'+encodeURIComponent(editingId):''),editingId?'PUT':'POST',record));
  dialog.close();showToast('Registro guardado correctamente.');
  } catch(e) { document.querySelector('#form-message').textContent = e.message; }
  finally { savingRecord = false; btn.disabled = false; }
});

function createId(type, config) {
  if (type === 'reservation') {
    const year = new Date().getFullYear();
    const numbers = data.reservations
      .map(item => Number(String(item.id).match(/^RS-\d{4}-(\d+)$/)?.[1] || 0));
    return `RS-${year}-${String(Math.max(0, ...numbers) + 1).padStart(3, '0')}`;
  }

  const numbers = data[config.collection]
    .map(item => Number(String(item.id).match(/-(\d+)$/)?.[1] || 0));
  return `${config.prefix}-${String(Math.max(0, ...numbers) + 1).padStart(3, '0')}`;
}

function renderAll() {
  renderMetrics(); renderClients(); renderDeceased(); renderServices(); renderReservations(); renderPickups(); renderTracking(); renderPayments(); renderUsers(); renderRequests(); renderResourcePanel(); renderAuditPanel();
}

function renderMetrics() {
  const activeReservations = data.reservations.filter(item => !['Finalizado', 'Cancelada'].includes(item.status));
  document.querySelector('#metrics').innerHTML = [
    ['Servicios activos', activeReservations.length, 'reservas en proceso'], ['Clientes', data.clients.length, 'responsables registrados'], ['Catálogo disponible', data.services.filter(item => item.active).length, 'servicios activos'], ['Solicitudes de recojo', data.pickups.length, 'registradas hasta hoy']
  ].map(([label, value, detail]) => `<article class="metric-card"><span>${label}</span><strong>${value}</strong><small>${detail}</small></article>`).join('');
  document.querySelector('#upcoming-list').innerHTML = data.reservations.filter(item => !['Cancelada','Finalizado'].includes(item.status)&&new Date(item.date+'T'+item.time)>=new Date()).sort((a, b) => `${a.date}${a.time}`.localeCompare(`${b.date}${b.time}`)).slice(0, 5).map(reservation => {
    const client = byId('clients', reservation.clientId); const service = byId('services', reservation.serviceId); const date = new Date(`${reservation.date}T12:00:00`);
    return `<div class="upcoming-item"><div class="date-box"><strong>${String(date.getDate()).padStart(2, '0')}</strong>${date.toLocaleDateString('es-PE', { month: 'short' })}</div><div><h3>${escapeHtml(client?.name || 'Sin cliente')}</h3><p>${escapeHtml(service?.name || 'Sin servicio')} · ${reservation.time}</p></div><span class="status-pill ${slug(reservation.status)}">${reservation.status}</span></div>`;
  }).join('') || '<p class="empty-row">No hay servicios programados.</p>';
  const statuses = ['Por confirmar', 'En preparación', 'En ceremonia', 'Finalizado','Cancelada'];
  document.querySelector('#status-summary').innerHTML = statuses.map(status => {
    const count = data.reservations.filter(item => item.status === status).length; const percent = data.reservations.length ? Math.round(count / data.reservations.length * 100) : 0;
    return `<div class="status-row"><div><span>${status}</span><strong>${count}</strong></div><div class="bar"><span style="width:${percent}%"></span></div></div>`;
  }).join('');
}

function renderClients() {
  const tbody = document.querySelector('#clients-table tbody');
  tbody.innerHTML = data.clients.map(item => {
    const service = byId('services', item.serviceId);
    return `<tr><td><strong>${escapeHtml(item.name)}</strong><small>${escapeHtml(item.email || item.document || item.id)}</small></td><td><span class="status-pill">${escapeHtml(item.funnelStage || 'Entrante')}</span></td><td><strong>${escapeHtml(item.phone || '—')}</strong><small>${escapeHtml(item.contactMethod || 'Sin medio')}</small></td><td>${escapeHtml(service?.name || 'Sin servicio')}</td><td>${displayDate(item.created)}</td><td><button class="action-button" data-edit="client" data-id="${item.id}">Editar</button></td></tr>`;
  }).join('') || emptyRow(6, 'No hay clientes registrados.');
  document.querySelector('#clients-count').textContent = `${data.clients.length} registros`;
}

function renderDeceased() {
  document.querySelector('#deceased-table tbody').innerHTML = data.deceased.map(item => `<tr><td><strong>${escapeHtml(item.name)}</strong><small>${item.id}</small></td><td>${escapeHtml(item.document ? ((DOCUMENT_LABELS[item.documentType]||'Documento')+' · '+item.document+(item.documentCountry?' ('+item.documentCountry+')':'')) : 'No registrado')}</td><td>${displayDate(item.deathDate)}</td><td>${escapeHtml(byId('clients', item.clientId)?.name || 'Sin asociación')}</td><td><button class="action-button" data-edit="deceased" data-id="${item.id}">Editar</button></td></tr>`).join('') || emptyRow(5, 'No hay personas registradas.');
  document.querySelector('#deceased-count').textContent = `${data.deceased.length} registros`;
}

function renderResourcePanel(){
 const view=document.querySelector('#view-services');if(!view)return;let panel=view.querySelector('#resource-panel');if(!panel){panel=document.createElement('div');panel.id='resource-panel';panel.className='panel';view.append(panel);}
 const admin=currentUser?.role==='Administrador';panel.innerHTML=`<h2>Recursos e inventario</h2><p>Capacidad simultánea o stock. Vincula los recursos a los servicios del catálogo. Las reservas bloquean una unidad de cada recurso.</p>${admin?'<button class="action-button" data-create-resource>Registrar recurso</button>':''}<div class="table-wrap"><table><thead><tr><th>Recurso</th><th>Tipo</th><th>Capacidad total</th><th>Stock libre</th><th>Preparación</th><th>Estado</th><th></th></tr></thead><tbody>${(data.resources||[]).map(x=>`<tr><td>${escapeHtml(x.name)}</td><td>${x.kind==='CONSUMIBLE'?'Consumible':'Reutilizable'}</td><td>${x.capacity}</td><td>${x.available??'Por horario'}</td><td>${x.bufferMinutes} min</td><td>${x.active?'Activo':'Inactivo'}</td><td>${admin?`<button class="action-button" data-edit="resource" data-id="${escapeHtml(x.id)}">Editar</button>`:''}</td></tr>`).join('')||'<tr><td colspan="7">No hay recursos configurados. Registra el inventario real.</td></tr>'}</tbody></table></div>`;
 const create=panel.querySelector('[data-create-resource]');if(create)create.addEventListener('click',()=>openForm('resource'));
}
function renderAuditPanel(){const view=document.querySelector('#view-users');if(!view||currentUser?.role!=='Administrador')return;let panel=view.querySelector('#audit-panel');if(!panel){panel=document.createElement('div');panel.id='audit-panel';panel.className='panel';view.append(panel);}panel.innerHTML=`<h2>Últimos movimientos de auditoría</h2><div class="table-wrap"><table><thead><tr><th>Usuario (ID)</th><th>Módulo</th><th>Registro</th><th>Acción</th><th>Fecha/hora</th></tr></thead><tbody>${(data.audit||[]).map(x=>`<tr><td>${escapeHtml(x.actorId)}</td><td>${escapeHtml(x.module)}</td><td>${escapeHtml(x.recordId)}</td><td>${escapeHtml(x.action)}</td><td>${escapeHtml(x.at)}</td></tr>`).join('')}</tbody></table></div>`;}
function renderServices() {
  document.querySelector('#services-grid').innerHTML = data.services.filter(item=>!document.querySelector('#active-only').checked||item.active).map(item => `<article class="service-admin-card"><header><div><p class="eyebrow">${item.id}</p><h2>${escapeHtml(item.name)}</h2></div><span class="availability ${item.active ? 'active' : 'inactive'}">${item.active ? 'Disponible' : 'Inactivo'}</span></header><p>${escapeHtml(item.description)} · ${item.durationMinutes} min</p><p>${escapeHtml(item.serviceKind||'GENERAL')} · Recursos: ${escapeHtml((item.resourceIds||[]).map(id=>byId('resources',id)?.name||id).join(', ')||'No configurados')}</p><footer><strong>${money(item.price)}</strong><button class="action-button" data-edit="service" data-id="${item.id}">Editar</button></footer></article>`).join('');
}

function renderReservations() {
  document.querySelector('#reservations-table tbody').innerHTML = data.reservations.map(item => `<tr><td><strong>${item.id}</strong><small>${escapeHtml(byId('deceased', item.deceasedId)?.name || '')}</small></td><td>${escapeHtml(byId('clients', item.clientId)?.name || '—')}</td><td>${escapeHtml(byId('services', item.serviceId)?.name || '—')}</td><td>${displayDate(item.date)} · ${item.time}</td><td><span class="status-pill ${slug(item.status)}">${item.status}</span></td><td><button class="action-button" data-edit="reservation" data-id="${item.id}">Editar</button> ${['Por confirmar','En preparación'].includes(item.status) ? `<button class="action-button" data-cancel="${item.id}">Cancelar</button> <button class="action-button" data-refund="${item.id}">Devolución</button>` : ''} <button class="action-button" data-detail="${item.id}">Detalle</button></td></tr>`).join('') || emptyRow(6, 'No hay reservas registradas.');
  document.querySelector('#reservations-count').textContent = `${data.reservations.length} reservas`;
}

function renderPickups() {
  const tbody = document.querySelector('#pickups-table tbody');
  if (!tbody) return;

  tbody.innerHTML = data.pickups.map(item => {
    const deceased = byId('deceased', item.deceasedId);
    const client = byId('clients', item.clientId);

    return `<tr><td><strong>${escapeHtml(item.id)}</strong></td><td><strong>${escapeHtml(deceased?.name || 'Sin fallecido')}</strong></td><td>${escapeHtml(client?.name || 'Sin responsable')}</td><td>${escapeHtml(item.pickupAddress || '—')}</td><td>${escapeHtml(item.destinationAddress || '—')}</td><td>${displayDate(item.date)} · ${escapeHtml(item.time || '—')}</td><td><span class="status-pill ${slug(item.status || 'Solicitado')}">${escapeHtml(item.status || 'Solicitado')}</span></td><td><button class="action-button" data-edit="pickup" data-id="${item.id}">Editar</button></td></tr>`;
  }).join('') || emptyRow(8, 'No hay solicitudes de recojo registradas.');

  document.querySelector('#pickups-count').textContent = `${data.pickups.length} solicitudes`;
}

function renderTracking() {
  document.querySelector('#tracking-grid').innerHTML = data.reservations.filter(item=>[item.id,byId('clients',item.clientId)?.name,byId('services',item.serviceId)?.name].join(' ').toLowerCase().includes(document.querySelector('#tracking-search').value.toLowerCase())).map(item => `<article class="tracking-card"><header><div><p class="eyebrow">${item.id}</p><h2>${escapeHtml(byId('clients', item.clientId)?.name || '')}</h2><p>${escapeHtml(byId('services', item.serviceId)?.name || '')} · ${displayDate(item.date)}</p></div><span class="status-pill ${slug(item.status)}">${item.status}</span></header><select data-status-for="${item.id}" aria-label="Actualizar estado de ${item.id}">${[item.status,...(['Por confirmar','En preparación','En ceremonia'].includes(item.status)?[['Por confirmar','En preparación','En ceremonia','Finalizado'][['Por confirmar','En preparación','En ceremonia'].indexOf(item.status)+1]]:[])].map(status => `<option ${status === item.status ? 'selected' : ''}>${status}</option>`).join('')}</select><ul class="history">${[...(item.history || [])].reverse().map(entry => `<li><strong>${entry.status}</strong><br>${escapeHtml(entry.at)} · ${escapeHtml(entry.user||'Sistema')} · ${escapeHtml(entry.reason||'')}</li>`).join('')}</ul></article>`).join('') || '<div class="panel empty-row">No hay servicios para seguimiento.</div>';
}

function renderPayments() {
  document.querySelector('#payments-table tbody').innerHTML = data.payments.map(item => `<tr><td><strong>${item.id}</strong></td><td>${item.reservationId}</td><td>${displayDate(item.date)}</td><td>${escapeHtml(item.method)}</td><td><strong>${money(item.amount)}</strong></td><td><span class="status-pill">${item.status}</span></td></tr>`).join('') || emptyRow(6, 'No hay pagos registrados.');
  document.querySelector('#payments-count').textContent = `${data.payments.length} pagos`;
}

function renderUsers() {
  document.querySelector('#users-table tbody').innerHTML = data.users.map(item => `<tr><td><strong>${escapeHtml(item.name)}</strong><small>${item.id}</small></td><td>${escapeHtml(item.email)}</td><td>${item.role}</td><td><span class="status-pill">${item.active ? 'Activo' : 'Inactivo'}</span></td><td><button class="action-button" data-edit="user" data-id="${item.id}">Editar acceso</button></td></tr>`).join('');
}

function emptyRow(cols, message) { return `<tr class="empty-row"><td colspan="${cols}">${message}</td></tr>`; }

function renderRequests(){document.querySelector('#requests-table tbody').innerHTML=data.requests.map(x=>`<tr><td>${escapeHtml(x.name)}</td><td>${escapeHtml(x.phone)}</td><td>${escapeHtml(x.reason)}: ${escapeHtml(x.message)}</td><td>${escapeHtml(x.status)}</td><td><button class="action-button" data-request="${x.id}" data-next="${x.status==='Pendiente'?'Atendida':'Pendiente'}">Actualizar</button></td></tr>`).join('')||emptyRow(5,'No hay solicitudes.');}
function detail(r){const paid=data.payments.filter(x=>x.reservationId===r.id).reduce((a,x)=>a+Number(x.amount),0),refund=data.refunds.filter(x=>x.reservationId===r.id).reduce((a,x)=>a+Number(x.amount),0);document.querySelector('#detail-content').textContent=`Reserva: ${r.id}
Cliente: ${byId('clients',r.clientId)?.name}
Fallecido: ${byId('deceased',r.deceasedId)?.name}
Servicio: ${byId('services',r.serviceId)?.name}
Fecha: ${r.date} ${r.time}
Velorio: ${r.wakeStart||'No programado'} — ${r.wakeEnd||'—'}
Destino final: ${r.dispositionType||'No programado'} ${r.dispositionAt||''}
Recursos: ${(r.resourceIds||[]).map(id=>byId('resources',id)?.name||id).join(', ')||'Sin recursos configurados'}
Estado operativo: ${r.status}`+(currentUser.role==='Operaciones'?'':`
Precio contratado: ${money(r.price)}
Abonos: ${money(paid)}
Devoluciones: ${money(refund)}
Saldo: ${money(r.status==='Cancelada'?0:Math.max(0,Number(r.price)-paid+refund))}`);document.querySelector('#detail-dialog').showModal();}
document.addEventListener('click',async event=>{const edit=event.target.closest('[data-edit]'),cancel=event.target.closest('[data-cancel]'),refund=event.target.closest('[data-refund]'),det=event.target.closest('[data-detail]'),request=event.target.closest('[data-request]');if(edit){openForm(edit.dataset.edit,edit.dataset.id);return;}if(det){detail(byId('reservations',det.dataset.detail));return;}if(!(cancel||refund||request)||changingRecord)return;changingRecord=true;try{if(cancel){const reason=prompt('Motivo de cancelación:');if(!reason?.trim())return;applyState(await api('reservations/'+cancel.dataset.cancel+'/cancel','POST',{reason}));}if(refund){const amount=Number(prompt('Monto efectivamente devuelto:'));if(!amount)return;const reference=prompt('Referencia del comprobante de devolución:');if(!reference?.trim())return;if(!confirm('¿Confirmas que el dinero ya fue devuelto?'))return;applyState(await api('reservations/'+refund.dataset.refund+'/refund','POST',{amount,reference}));}if(request)applyState(await api('requests/'+request.dataset.request+'/status','POST',{status:request.dataset.next}));}catch(e){showToast(e.message);}finally{changingRecord=false;}});
document.addEventListener('change',async e=>{if(!e.target.matches('[data-status-for]'))return;const r=byId('reservations',e.target.dataset.statusFor),status=e.target.value;if(status===r.status)return;if(!confirm('¿Confirmar cambio de estado?')){e.target.value=r.status;return;}try{applyState(await api('reservations/'+r.id+'/status','POST',{status}));}catch(ex){e.target.value=r.status;showToast(ex.message);}});
document.querySelector('#detail-close').addEventListener('click',()=>document.querySelector('#detail-dialog').close());
document.querySelector('#tracking-search').addEventListener('input',()=>{renderTracking();applyPermissions();});document.querySelector('#active-only').addEventListener('change',()=>{renderServices();applyPermissions();});
document.querySelectorAll('[data-table-filter]').forEach(input => input.addEventListener('input', () => {
  const value = input.value.toLowerCase();
  document.querySelectorAll(`#${input.dataset.tableFilter} tbody tr`).forEach(row => row.hidden = !row.textContent.toLowerCase().includes(value));
}));

document.querySelector('#global-search').addEventListener('input', event => {
  const query = event.target.value.trim().toLowerCase();
  if (query.length < 2) return;
  const match = [
    ...data.clients.map(item => ({ view: 'clients', text: `${item.name} ${item.document || ''} ${item.email || ''} ${item.phone || ''} ${item.funnelStage || ''}` })),
    ...data.reservations.map(item => ({ view: 'reservations', text: `${item.id} ${byId('clients', item.clientId)?.name}` })),
    ...data.pickups.map(item => ({ view: 'pickups', text: `${item.id} ${byId('deceased', item.deceasedId)?.name || ''} ${byId('clients', item.clientId)?.name || ''} ${item.pickupAddress || ''} ${item.destinationAddress || ''} ${item.status || ''}` })),
    ...data.services.map(item => ({ view: 'services', text: item.name }))
  ].find(item => permissions[currentUser?.role]?.includes(item.view) && item.text.toLowerCase().includes(query));
  if(match){showView(match.view);const filter=document.querySelector(`#view-${match.view} [data-table-filter]`);if(filter){filter.value=query;filter.dispatchEvent(new Event('input'));}else if(match.view==='services'){document.querySelectorAll('#services-grid article').forEach(el=>el.hidden=!el.textContent.toLowerCase().includes(query));}}
});

let toastTimer;
function showToast(message) { toast.textContent = message; toast.classList.add('show'); clearTimeout(toastTimer); toastTimer = setTimeout(() => toast.classList.remove('show'), 3000); }

api('state').then(enter).catch(()=>{});

