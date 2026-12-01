const menuButton = document.querySelector('.menu-toggle');
const menu = document.querySelector('.main-nav');
const dialog = document.querySelector('#assistance-dialog');
const form = document.querySelector('#assistance-form');
const toast = document.querySelector('#toast');

document.querySelector('#year').textContent = new Date().getFullYear();

menuButton?.addEventListener('click', () => {
  const open = menu.classList.toggle('open');
  menuButton.setAttribute('aria-expanded', String(open));
});

menu?.querySelectorAll('a').forEach((link) => {
  link.addEventListener('click', () => {
    menu.classList.remove('open');
    menuButton?.setAttribute('aria-expanded', 'false');
  });
});

document.querySelectorAll('[data-open-assistance]').forEach((button) => {
  button.addEventListener('click', () => {
    dialog.showModal();
    document.body.classList.add('dialog-open');
  });
});

document.querySelector('.dialog-close')?.addEventListener('click', () => dialog.close());
dialog?.addEventListener('click', (event) => {
  if (event.target === dialog) dialog.close();
});
dialog?.addEventListener('close', () => document.body.classList.remove('dialog-open'));

let sendingAssistance = false;
let assistanceRequestId = null;
function newAssistanceRequestId() { return Array.from(crypto.getRandomValues(new Uint8Array(8)), b => b.toString(16).padStart(2, '0')).join(''); }
form?.addEventListener('submit', async event => {
  event.preventDefault();
  if (sendingAssistance) return;
  sendingAssistance = true;
  const button = form.querySelector('[type=submit]');
  const status = form.querySelector('.form-status');
  if (button) button.disabled = true;
  try {
    assistanceRequestId ||= newAssistanceRequestId();
    const body = {...Object.fromEntries(new FormData(form)), requestId: assistanceRequestId};
    const res = await fetch('/api/assistance', {method:'POST', headers:{'Content-Type':'application/json'}, body:JSON.stringify(body)});
    const obj = await res.json();
    if (!res.ok) throw new Error(obj.error || 'No se pudo registrar');
    status.textContent = 'Solicitud registrada: ' + obj.id;
    form.reset();
    assistanceRequestId = null;
  } catch(e) { status.textContent = e.message; }
  finally { sendingAssistance = false; if (button) button.disabled = false; }
});

let toastTimer;
function showToast(message) {
  toast.textContent = message;
  toast.classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toast.classList.remove('show'), 4200);
}

document.querySelectorAll('[data-service]').forEach((button) => {
  button.addEventListener('click', () => {
    showToast(`${button.dataset.service}: podemos personalizar este servicio según las necesidades de tu familia.`);
  });
});

document.querySelectorAll('.accordion details').forEach((item) => {
  item.addEventListener('toggle', () => {
    if (!item.open) return;
    document.querySelectorAll('.accordion details').forEach((other) => {
      if (other !== item) other.open = false;
    });
  });
});

const observer = new IntersectionObserver((entries) => {
  entries.forEach((entry) => {
    if (entry.isIntersecting) {
      entry.target.classList.add('visible');
      observer.unobserve(entry.target);
    }
  });
}, { threshold: 0.12 });

document.querySelectorAll('.reveal').forEach((element) => observer.observe(element));
