/*
 * Frontend de ventas de entradas.
 * - Inicia sesión con Microsoft Entra ID (Azure AD) usando MSAL (flujo Authorization Code + PKCE).
 * - Llama al API Gateway (/bff/...) con el token de acceso en la cabecera Authorization.
 * - Los datos y la autorización las valida el backend (Spring Security): este código solo muestra la interfaz.
 */
(function () {
  'use strict';

  // La página se sirve en <gateway>[/stage]/app/index.html; la API cuelga de <gateway>[/stage]/bff/...
  const base = location.pathname.replace(/\/app\/[^/]*$/, '');
  const api = (path) => base + path;
  const redirectUri = location.origin + base + '/app/index.html';

  const $ = (id) => document.getElementById(id);
  const clp = (n) => Number(n).toLocaleString('es-CL', { style: 'currency', currency: 'CLP', maximumFractionDigits: 0 });
  const fecha = (iso) => new Date(iso).toLocaleString('es-CL', { dateStyle: 'long', timeStyle: 'short' });

  /** Crea un elemento DOM sin usar innerHTML (evita inyección de HTML). */
  function h(tag, attrs, ...children) {
    const el = document.createElement(tag);
    Object.entries(attrs || {}).forEach(([k, v]) => {
      if (k === 'class') el.className = v;
      else if (k.startsWith('on')) el.addEventListener(k.slice(2), v);
      else el.setAttribute(k, v);
    });
    children.flat().forEach((c) => el.append(c instanceof Node ? c : document.createTextNode(String(c))));
    return el;
  }

  let msalApp = null, account = null, cfg = null;

  function aviso(texto, error) {
    const box = $('aviso');
    box.hidden = !texto;
    box.textContent = texto || '';
    box.classList.toggle('err', !!error);
  }

  async function init() {
    $('btnLogin').addEventListener('click', login);
    $('btnLogout').addEventListener('click', logout);
    $('btnEventos').addEventListener('click', cargarEventos);
    $('btnTickets').addEventListener('click', cargarMisTickets);
    $('btnColas').addEventListener('click', cargarColas);

    try {
      const r = await fetch(api('/app/config'));
      cfg = await r.json();
    } catch (e) {
      aviso('No se pudo leer la configuración del frontend (' + e.message + ').', true);
      return;
    }
    if (!cfg.tenantId || !cfg.clientId) {
      aviso('Falta configurar el login: define AZURE_TENANT_ID y SPA_CLIENT_ID en el servidor. ' +
            'URI de redirección que debe registrarse en Azure (tipo "Aplicación de página única"): ' + redirectUri, true);
      $('btnLogin').disabled = true;
      return;
    }

    msalApp = new msal.PublicClientApplication({
      auth: {
        clientId: cfg.clientId,
        authority: 'https://login.microsoftonline.com/' + cfg.tenantId,
        redirectUri: redirectUri,
        postLogoutRedirectUri: redirectUri
      },
      cache: { cacheLocation: 'sessionStorage' }
    });

    try {
      const result = await msalApp.handleRedirectPromise();
      if (result && result.account) msalApp.setActiveAccount(result.account);
    } catch (e) {
      aviso('Error al iniciar sesión: ' + (e.errorMessage || e.message), true);
    }
    account = msalApp.getActiveAccount() || msalApp.getAllAccounts()[0] || null;
    if (account) msalApp.setActiveAccount(account);
    pintarSesion();
  }

  function login() {
    msalApp.loginRedirect({ scopes: ['openid', 'profile', cfg.apiScope] });
  }

  function logout() {
    msalApp.logoutRedirect({ account: account });
  }

  // Los roles de la API (GESTOR / DESCARGA) viajan en el token de ACCESO, no en el de identidad.
  let rolesToken = [];
  function roles() { return rolesToken; }

  async function cargarRoles() {
    try {
      const t = await token();
      const payload = JSON.parse(atob(t.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')));
      rolesToken = Array.isArray(payload.roles) ? payload.roles : [];
    } catch (e) {
      rolesToken = [];
    }
  }

  async function pintarSesion() {
    const conectado = !!account;
    $('btnLogin').hidden = conectado;
    $('btnLogout').hidden = !conectado;
    $('userBox').hidden = !conectado;
    $('anon').hidden = conectado;
    $('app').hidden = !conectado;
    if (!conectado) return;
    $('userName').textContent = account.name || account.username;
    await cargarRoles();
    $('roles').replaceChildren(...(roles().length
      ? roles().map((r) => h('span', { class: 'chip' }, r))
      : [h('span', { class: 'muted' }, 'sin roles asignados')]));
    cargarEventos(); cargarMisTickets(); cargarColas();
  }

  async function token() {
    const req = { scopes: [cfg.apiScope], account: account };
    try {
      return (await msalApp.acquireTokenSilent(req)).accessToken;
    } catch (e) {
      await msalApp.acquireTokenRedirect(req); // vuelve a pedir el consentimiento/inicio de sesión
      throw e;
    }
  }

  /** Llama al API Gateway con el token de acceso (Bearer). */
  async function llamar(path, opciones) {
    const t = await token();
    const o = Object.assign({}, opciones);
    o.headers = Object.assign({ Authorization: 'Bearer ' + t }, o.headers || {});
    return fetch(api(path), o);
  }

  function mensajeError(resp, cuerpo) {
    if (resp.status === 401) return 'Tu sesión no es válida (401). Vuelve a iniciar sesión.';
    if (resp.status === 403) return 'Tu usuario no tiene el rol necesario para esta acción (403).';
    try {
      const j = JSON.parse(cuerpo);
      return (j.detail || j.title || cuerpo) + ' (' + resp.status + ')';
    } catch (e) { return 'Error ' + resp.status; }
  }

  // ------------------------------------------------------------- Eventos y compra
  async function cargarEventos() {
    const cont = $('eventos');
    cont.replaceChildren(h('span', { class: 'muted' }, 'Cargando eventos…'));
    const resp = await llamar('/bff/eventos');
    const texto = await resp.text();
    if (!resp.ok) { cont.replaceChildren(h('span', { class: 'err' }, mensajeError(resp, texto))); return; }
    const eventos = JSON.parse(texto);
    cont.replaceChildren(...eventos.map(tarjetaEvento));
  }

  function tarjetaEvento(ev) {
    const sel = h('select', {}, ...[1, 2, 3, 4, 5].map((n) => h('option', { value: n }, n)));
    const btn = h('button', { class: 'btn primary', type: 'button' }, 'Comprar');
    btn.addEventListener('click', () => comprar(ev, Number(sel.value), btn));
    return h('div', { class: 'evento' },
      h('h4', {}, ev.nombre),
      h('div', { class: 'muted' }, fecha(ev.fecha)),
      h('div', { class: 'precio' }, clp(ev.precio)),
      h('div', { class: 'muted' }, ev.entradasDisponibles + ' entradas disponibles'),
      h('div', { class: 'acciones' }, h('label', {}, 'Cantidad: '), sel, btn));
  }

  async function comprar(ev, cantidad, btn) {
    btn.disabled = true;
    aviso('');
    try {
      const resp = await llamar('/bff/compras', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ eventoId: ev.id, cantidad: cantidad })
      });
      const texto = await resp.text();
      if (!resp.ok) { aviso(mensajeError(resp, texto), true); return; }
      mostrarResumen(JSON.parse(texto));
      cargarEventos(); cargarMisTickets(); cargarColas();
    } catch (e) {
      aviso('No se pudo completar la compra: ' + e.message, true);
    } finally {
      btn.disabled = false;
    }
  }

  function mostrarResumen(r) {
    const c = r.compra;
    const fila = (k, v) => h('tr', {}, h('th', {}, k), h('td', {}, v));
    $('tablaResumen').replaceChildren(
      fila('Evento', c.eventoNombre + ' (' + c.eventoCodigo + ')'),
      fila('Fecha del evento', fecha(c.eventoFecha)),
      fila('Número de entradas', c.cantidad),
      fila('Precio unitario', clp(c.precioUnitario)),
      fila('Total', clp(c.total)),
      fila('N° de compra', c.id));
    $('ticketsCompra').replaceChildren(...r.tickets.map(itemTicket));
    $('colaInfo').textContent = 'Mensaje de la compra enviado a: ' + r.cola.replace('_', ' ').toLowerCase();
    $('resumen').hidden = false;
    $('resumen').scrollIntoView({ behavior: 'smooth' });
  }

  // ------------------------------------------------------------- Tickets
  function itemTicket(t) {
    const btn = h('button', { class: 'btn small', type: 'button' }, 'Descargar PDF');
    btn.addEventListener('click', () => descargar(t.id, btn));
    return h('li', {}, h('span', {}, 'Ticket #' + t.id + ' · ' + t.eventName + ' · asiento ' + t.seat), btn);
  }

  async function cargarMisTickets() {
    const lista = $('misTickets');
    const uid = String((account.idTokenClaims && (account.idTokenClaims.oid || account.idTokenClaims.sub)) || '')
      .replace(/[^A-Za-z0-9_-]/g, '-').slice(0, 50);
    const resp = await llamar('/bff/tickets?userId=' + encodeURIComponent(uid));
    const texto = await resp.text();
    if (!resp.ok) { lista.replaceChildren(h('li', { class: 'err' }, mensajeError(resp, texto))); return; }
    const tickets = JSON.parse(texto);
    lista.replaceChildren(...(tickets.length ? tickets.map(itemTicket) : [h('li', { class: 'muted' }, 'Aún no tienes tickets.')]));
  }

  async function descargar(id, btn) {
    btn.disabled = true;
    aviso('');
    try {
      const resp = await llamar('/bff/tickets/' + id + '/download');
      if (!resp.ok) { aviso(mensajeError(resp, await resp.text()), true); return; }
      const blob = await resp.blob();
      window.open(URL.createObjectURL(blob), '_blank');
    } catch (e) {
      aviso('No se pudo descargar el ticket: ' + e.message, true);
    } finally {
      btn.disabled = false;
    }
  }

  // ------------------------------------------------------------- Colas
  async function cargarColas() {
    const box = $('colas');
    const resp = await llamar('/bff/queue/status');
    const texto = await resp.text();
    if (!resp.ok) { box.replaceChildren(h('span', { class: 'err' }, mensajeError(resp, texto))); return; }
    const s = JSON.parse(texto);
    box.textContent = 'Cola 1 (' + s.queue1 + '): ' + s.messagesInQueue1 + ' mensaje(s) · Cola 2 de errores (' +
      s.queue2 + '): ' + s.messagesInQueue2 + ' mensaje(s)';
  }

  init();
})();
