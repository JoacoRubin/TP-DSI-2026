// Recorrido automático de DonaTrack para la presentación final.
// Cada bloque corre solo y espera Espacio (o →, AvPág, Enter en la terminal) para pasar al siguiente.
// Uso: node recorrido.mjs [--url http://localhost:8080] [--grafana http://localhost:3000] [--sin-marca]
import { chromium } from 'playwright';
import { readFileSync, existsSync, readdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import path from 'node:path';
import readline from 'node:readline';

const AQUI = path.dirname(fileURLToPath(import.meta.url));
const RAIZ = path.resolve(AQUI, '..', '..');
const FOTOS = path.join(RAIZ, 'plataforma/soporte/src/main/resources/fotos-demo');
const DATOS_DEMO = path.join(RAIZ, 'plataforma/contratos/src/main/java/ar/utn/donatrack/contratos/demo/DatosDemo.java');

const args = process.argv.slice(2);
const opcion = (n, d) => { const i = args.indexOf(n); return i >= 0 && args[i + 1] ? args[i + 1] : d; };
const URL_FRONT = opcion('--url', 'http://localhost:8080').replace(/\/$/, '');
const URL_GRAFANA = opcion('--grafana', 'http://localhost:3000').replace(/\/$/, '');
const CON_MARCA = !args.includes('--sin-marca');
const ENSAYO = args.includes('--ensayo');       // avanza solo: para ensayar o probar sin tocar nada
const OCULTO = args.includes('--oculto');       // sin ventana (pruebas)
const CAPTURAS = opcion('--capturas', null);    // carpeta para guardar una captura al final de cada bloque

const CUENTAS = { admin: 'admin@donatrack.org', chofer: 'chofer@donatrack.org', ana: 'ana@donatrack.org' };
const CLAVE = claveDemo();

const dormir = ms => new Promise(r => setTimeout(r, ms));
const clave = texto => texto.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');

// ---------------------------------------------------------------- datos del seed

function claveDemo() {
  const fuente = readFileSync(DATOS_DEMO, 'utf8');
  return (fuente.match(/CLAVE_DEMO\s*=\s*"([^"]+)"/) || [])[1] || 'Demo1234!';
}

/** Nombre de entidad → correo, leído de DatosDemo.java para no duplicar el seed. */
function correosDeEntidades() {
  const fuente = readFileSync(DATOS_DEMO, 'utf8');
  const constantes = Object.fromEntries([...fuente.matchAll(/String (\w+)\s*=\s*"([^"]+@donatrack\.org)"/g)].map(m => [m[1], m[2]]));
  const mapa = {};
  for (const m of fuente.matchAll(/new EntidadDemo\(\s*\w+,\s*(?:"([^"]+)"|(\w+)),\s*"([^"]+)"/g)) {
    mapa[m[3]] = m[1] || constantes[m[2]];
  }
  return mapa;
}

function fotoPara(descripcion) {
  const sub = descripcion.replace(/^\d+\s+\S+\s+de\s+/i, '');
  const exacta = path.join(FOTOS, clave(sub) + '.jpg');
  if (existsSync(exacta)) return exacta;
  return path.join(FOTOS, readdirSync(FOTOS).find(f => f.endsWith('.jpg')));
}

// ---------------------------------------------------------------- navegador

async function lanzar(opciones) {
  for (const channel of ['chrome', 'msedge', undefined]) {
    try { return await chromium.launch({ ...opciones, channel }); } catch { /* probar el siguiente */ }
  }
  throw new Error('No encontré Chrome, Edge ni el Chromium de Playwright (npx playwright install chromium).');
}

async function iniciarSesion(pagina, email, { visible = true } = {}) {
  await pagina.context().clearCookies();
  await pagina.goto(URL_FRONT + '/login');
  if (visible) {
    await pagina.locator('#email').pressSequentially(email, { delay: 45 });
    await pagina.locator('#clave').pressSequentially(CLAVE, { delay: 45 });
    await dormir(400);
  } else {
    await pagina.fill('#email', email);
    await pagina.fill('#clave', CLAVE);
  }
  await Promise.all([pagina.waitForURL(u => !u.pathname.startsWith('/login')), pagina.click('form[action="/login"] button[type=submit]')]);
  await pagina.waitForLoadState('networkidle');
}

async function aceptarDialogo(pagina) {
  const aceptar = pagina.locator('dialog[open] [data-aceptar]');
  try { await aceptar.waitFor({ timeout: 2500 }); } catch { return; }
  await dormir(1500); // que se llegue a leer
  await aceptar.click();
}

async function resaltar(locator, ms = 3000) {
  try {
    await locator.first().scrollIntoViewIfNeeded();
    await locator.first().evaluate((el, ms) => {
      const antes = el.style.outline;
      el.style.outline = '4px solid #F5B800';
      el.style.outlineOffset = '4px';
      setTimeout(() => { el.style.outline = antes; }, ms);
    }, ms);
  } catch { /* si no está, seguimos */ }
}

const desplazar = (pagina, y) => pagina.evaluate(y => window.scrollTo({ top: y, behavior: 'smooth' }), y);

async function hasta(condicion, { intentos = 20, cada = 1500 } = {}) {
  for (let i = 0; i < intentos; i++) {
    if (await condicion()) return true;
    await dormir(cada);
  }
  return false;
}

// ---------------------------------------------------------------- preparación (antes de presentar)

async function preparar(navegador) {
  const ctx = await navegador.newContext();
  const p = await ctx.newPage();
  const estado = {};

  await iniciarSesion(p, CUENTAS.ana, { visible: false });
  await p.goto(URL_FRONT + '/donante/donaciones');
  const enDeposito = await p.locator('tr', { hasText: 'En depósito' }).evaluateAll(filas => filas.map(f => ({
    id: f.querySelector('a[href^="/donante/donaciones/"]').getAttribute('href').split('/')[3],
    descripcion: f.querySelector('td').innerText.split('\n')[0].trim(),
  })));
  // El chofer demo maneja el camión AE123BC, que es de la sede Medrano: la planificación arma las rutas por sede,
  // así que una donación de Mozart nunca le llegaría. La sede sale de la constancia ("recibidos en Medrano 951").
  const enMedrano = [];
  for (const d of enDeposito) {
    await p.goto(`${URL_FRONT}/donante/donaciones/${d.id}/comprobante`);
    if ((await p.content()).includes('Medrano 951')) enMedrano.push(d);
  }
  await p.goto(URL_FRONT + '/donante/donaciones');
  const propias = await p.$$eval('a[href^="/donante/donaciones/"]', as => as.map(a => a.getAttribute('href').split('/')[3]));

  // La donación del recorrido tiene que tener algún destino posible en el matchmaking.
  await iniciarSesion(p, CUENTAS.admin, { visible: false });
  const conDestino = async id => {
    await p.goto(`${URL_FRONT}/admin/asignaciones/${id}`);
    return (await p.locator('form[action$="/confirmacion"]').count()) > 0;
  };
  for (const d of enMedrano) {
    if (!(await conDestino(d.id))) {
      await p.locator('form[action$="/evaluacion"] button').click();
      await hasta(() => conDestino(d.id), { intentos: 10 });
    }
    if (await conDestino(d.id)) { estado.donacion = d.id; estado.descripcion = d.descripcion; break; }
  }
  if (!estado.donacion) {
    throw new Error('Ana no tiene donaciones en el depósito de Medrano con destino posible. Pasa cuando la base es anterior a '
      + 'las dos sedes o ya se usó en un ensayo. Regenerá los datos desde la raíz del repo: detener, renombrar la carpeta '
      + 'data y volver a iniciar (con -Recompilar / --recompilar si hiciste git pull). Comandos en herramientas/recorrido-demo/README.md.');
  }

  await p.goto(URL_FRONT + '/admin/donaciones');
  const todas = await p.$$eval('a[href^="/admin/donaciones/"]', as => as.map(a => a.getAttribute('href').split('/')[3]));
  estado.ajena = todas.find(id => /^[0-9a-f-]{36}$/.test(id) && !propias.includes(id));

  try {
    const r = await fetch(URL_GRAFANA + '/api/health');
    estado.grafana = r.ok;
  } catch { estado.grafana = false; }

  await ctx.close();
  return estado;
}

// ---------------------------------------------------------------- simulación del camión (en segundo plano)

let simulador = null;

async function arrancarSimulacion(rutaUrl) {
  simulador = await lanzar({ headless: true });
  const p = await (await simulador.newContext()).newPage();
  await iniciarSesion(p, CUENTAS.chofer, { visible: false });
  await p.goto(rutaUrl);
  await p.locator('#simular').click();
}

async function frenarSimulacion() {
  if (simulador) { await simulador.close().catch(() => {}); simulador = null; }
}

// ---------------------------------------------------------------- los bloques

function bloques(p, estado) {
  const correos = correosDeEntidades();

  return [
    {
      titulo: 'Apertura — la portada y la última entrega',
      async correr() {
        await p.goto(URL_FRONT + '/');
        await dormir(5000); // el flujo animado con las dos sedes
        // El simulador: el auto entra a la sede Medrano (ilustrativo, no registra nada). Si no está, se saltea.
        await resaltar(p.locator('#simulador'), 3000);
        await p.locator('#llevar').click({ timeout: 2000 }).catch(() => {});
        await dormir(6000);
        await resaltar(p.locator('.remito'), 4000);
        await dormir(7000);
        await desplazar(p, 0);
      },
    },
    {
      titulo: 'Arquitectura — login: el token queda en el servidor (BFF)',
      async correr() {
        await iniciarSesion(p, CUENTAS.admin);
        await dormir(2000);
      },
    },
    {
      titulo: 'Patrones — matchmaking (Strategy) y estados (State)',
      async correr() {
        await p.goto(URL_FRONT + '/admin/asignaciones');
        await resaltar(p.locator('tr', { hasText: estado.descripcion.replace(/^\d+\s+\S+\s+de\s+/i, '') }), 3500);
        await dormir(3500);
        await p.goto(`${URL_FRONT}/admin/asignaciones/${estado.donacion}`);
        if (!(await p.locator('form[action$="/confirmacion"]').count())) {
          await p.locator('form[action$="/evaluacion"] button').click();
          await hasta(async () => {
            await p.goto(`${URL_FRONT}/admin/asignaciones/${estado.donacion}`);
            return (await p.locator('form[action$="/confirmacion"]').count()) > 0;
          });
        }
        await dormir(4000);
        await resaltar(p.getByRole('heading', { name: /Rankings por algoritmo/i }), 5000);
        await dormir(12000);
        const elegir = p.locator('form[action$="/confirmacion"]').first();
        estado.entidad = (await elegir.locator('xpath=ancestor::tr').locator('td').nth(1).innerText()).trim();
        await desplazar(p, 0);
        await resaltar(elegir.locator('button'), 3000);
        await dormir(3000);
        await elegir.locator('button').click();
        await aceptarDialogo(p);
        await p.waitForLoadState('networkidle');
        await dormir(2500);
        await p.goto(`${URL_FRONT}/admin/donaciones/${estado.donacion}`);
        await resaltar(p.locator('.linea-tiempo'), 5000);
      },
    },
    {
      titulo: 'Persistencia e integración — planificación, ruta y camión en el mapa',
      async correr() {
        await p.goto(URL_FRONT + '/admin/logistica');
        await resaltar(p.locator('tr', { hasText: estado.entidad || '' }), 3000);
        await dormir(3500);
        await p.locator('form[action="/admin/logistica/planificacion"] button').click();
        await aceptarDialogo(p);
        await p.waitForLoadState('networkidle');
        await hasta(async () => {
          await p.goto(URL_FRONT + '/admin/logistica');
          return (await p.locator('main').innerText()).includes('Planificada');
        });
        await resaltar(p.getByRole('heading', { name: /Rutas recientes/i }), 4000);
        await dormir(5000);

        await iniciarSesion(p, CUENTAS.chofer);
        await p.goto(URL_FRONT + '/chofer');
        const rutas = await p.$$eval('a[href^="/chofer/rutas/"]', as => as.map(a => a.getAttribute('href')));
        let rutaUrl = null;
        for (const r of rutas) {
          await p.goto(URL_FRONT + r);
          if (await p.locator('form[action$="/inicio"]').count()) { rutaUrl = URL_FRONT + r; break; }
        }
        if (rutaUrl) {
          await resaltar(p.locator('form[action$="/inicio"] button'), 2500);
          await dormir(2500);
          await p.locator('form[action$="/inicio"] button').click();
          await aceptarDialogo(p);
          await p.waitForLoadState('networkidle');
          await arrancarSimulacion(rutaUrl);
          await dormir(4000);
        }

        await iniciarSesion(p, CUENTAS.ana);
        await p.goto(URL_FRONT + '/donante/seguimiento');
      },
    },
    {
      titulo: 'Seguridad — el panel de Ana y una donación ajena',
      async correr() {
        await p.goto(URL_FRONT + '/donante');
        await resaltar(p.locator('.remito'), 4000);
        await dormir(8000);
        if (estado.ajena) {
          await p.goto(`${URL_FRONT}/donante/donaciones/${estado.ajena}`);
          await resaltar(p.locator('main'), 5000);
        }
      },
    },
    {
      titulo: 'Calidad y cierre — Grafana, la entidad recibe y la portada',
      async correr() {
        if (estado.grafana) {
          await p.goto(`${URL_GRAFANA}/d/donatrack?orgId=1&refresh=10s&kiosk`);
          await dormir(16000);
        }
        await frenarSimulacion();
        const correo = correos[estado.entidad];
        if (correo) {
          await iniciarSesion(p, correo);
          await resaltar(p.getByText('Viene en camino'), 4000);
          await dormir(6000);
          await p.goto(URL_FRONT + '/entidad/donaciones');
          // La entidad tiene otros camiones en camino (los de la demo): confirma la que trajo el AE123BC, la de Ana.
          const form = p.locator('article.tarjeta', { hasText: 'AE123BC' }).locator('form[action$="/recepcion"]').first();
          if (await form.count()) {
            await form.scrollIntoViewIfNeeded();
            await form.locator('input[type=file]').setInputFiles(fotoPara(estado.descripcion));
            await resaltar(form.locator('button'), 2500);
            await dormir(2500);
            await form.locator('button').click();
            await p.waitForLoadState('networkidle');
            await dormir(3000);
          }
        }
        await p.context().clearCookies();
        await p.goto(URL_FRONT + '/');
        await resaltar(p.locator('.remito'), 6000);
      },
    },
  ];
}

// ---------------------------------------------------------------- control por tecla

let avisar = null;
const esperarTecla = () => new Promise(r => { avisar = r; if (ENSAYO) setTimeout(siguiente, 2000); });
const siguiente = () => { if (avisar) { const r = avisar; avisar = null; r(); } };

const MARCA = `(() => {
  const PASAR = new Set([' ', 'ArrowRight', 'PageDown']);
  const ignorar = e => /^(INPUT|TEXTAREA|SELECT)$/.test(e.target && e.target.tagName);
  window.addEventListener('keydown', e => {
    if (!PASAR.has(e.key) || ignorar(e)) return;
    e.preventDefault(); e.stopPropagation();
    if (!e.repeat && window.__recorridoSiguiente) window.__recorridoSiguiente();
  }, true);
  window.addEventListener('keyup', e => { if (e.key === ' ' && !ignorar(e)) { e.preventDefault(); e.stopPropagation(); } }, true);
  const pintar = () => {
    if (!window.__recorridoEstado) return;
    window.__recorridoEstado().then(t => {
      if (!t) return;
      let m = document.getElementById('__recorrido');
      if (!m) {
        m = document.createElement('div'); m.id = '__recorrido';
        m.style.cssText = 'position:fixed;right:12px;bottom:12px;z-index:2147483647;padding:6px 10px;border-radius:6px;' +
          'font:600 13px system-ui,sans-serif;background:#1c2430;color:#f5f6f8;opacity:.85;pointer-events:none';
        document.documentElement.appendChild(m);
      }
      m.textContent = t;
    });
  };
  document.addEventListener('DOMContentLoaded', pintar);
  setInterval(pintar, 1000);
})();`;

async function main() {
  console.log(`DonaTrack — recorrido automático\nFront: ${URL_FRONT}\n`);
  const auxiliar = await lanzar({ headless: true });
  let estado;
  try {
    estado = await preparar(auxiliar);
  } catch (e) {
    console.error('No se pudo preparar el recorrido:', e.message);
    await auxiliar.close();
    process.exit(1);
  }
  await auxiliar.close();
  console.log(`Donación de Ana para el flujo: ${estado.descripcion}`);
  console.log(`Donación ajena para el bloque 5: ${estado.ajena || 'no encontrada (se salta)'}`);
  console.log(`Grafana: ${estado.grafana ? 'disponible' : 'no responde (se salta en el bloque 6)'}\n`);

  const navegador = await lanzar(OCULTO ? { headless: true } : { headless: false, args: ['--start-maximized', '--start-fullscreen'] });
  const ctx = await navegador.newContext({ viewport: OCULTO ? { width: 1366, height: 768 } : null, locale: 'es-AR' });
  let marca = 'Listo · Espacio para empezar';
  await ctx.exposeFunction('__recorridoSiguiente', siguiente);
  await ctx.exposeFunction('__recorridoEstado', () => (CON_MARCA ? marca : ''));
  await ctx.addInitScript(MARCA);
  const p = await ctx.newPage();
  p.setDefaultTimeout(20000);
  await p.goto(URL_FRONT + '/');

  const rl = readline.createInterface({ input: process.stdin });
  rl.on('line', l => (l.trim().toLowerCase() === 'q' ? terminar(0) : siguiente()));

  async function terminar(codigo) {
    rl.close();
    await frenarSimulacion();
    await navegador.close().catch(() => {});
    process.exit(codigo);
  }

  const lista = bloques(p, estado);
  console.log('Listo. Espacio / → / AvPág en el navegador (o Enter acá) pasa de bloque. "q" + Enter sale.\n');
  for (let i = 0; i < lista.length; i++) {
    await esperarTecla();
    marca = `Bloque ${i + 1}/${lista.length}`;
    console.log(`▶ Bloque ${i + 1}: ${lista[i].titulo}`);
    try {
      await lista[i].correr();
    } catch (e) {
      console.error(`  ⚠ El bloque ${i + 1} no terminó: ${e.message.split('\n')[0]}`);
    }
    if (CAPTURAS) await p.screenshot({ path: path.join(CAPTURAS, `bloque-${i + 1}.png`) }).catch(() => {});
    marca = i + 1 < lista.length ? `Bloque ${i + 1}/${lista.length} ✓ · Espacio ▸` : 'Fin del recorrido';
    console.log(i + 1 < lista.length ? '  listo, esperando la tecla' : '  fin');
  }
  await esperarTecla();
  await terminar(0);
}

main();
