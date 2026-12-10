// Ejecutar con: node --test front/src/test/js
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import vm from 'node:vm';

const fuente = readFileSync(fileURLToPath(new URL('../../main/resources/static/js/donatrack.js', import.meta.url)), 'utf8');

function cargarDonaTrack() {
  const window = {};
  const contexto = {
    window,
    document: { addEventListener() {}, querySelector() { return null; }, querySelectorAll() { return []; } },
    L: { divIcon: opciones => opciones },
  };
  vm.runInNewContext(fuente, contexto);
  return window.DonaTrack;
}

test('icono escapa el título: una razón social maliciosa no inyecta HTML en /mapa', () => {
  const DonaTrack = cargarDonaTrack();
  const icono = DonaTrack.icono('💚', 'Entrega a "><img src=x onerror=alert(1)>');

  assert.ok(!icono.html.includes('<img'), 'no debe quedar una etiqueta <img> ejecutable');
  assert.ok(icono.html.includes('aria-label="Entrega a &quot;&gt;&lt;img src=x onerror=alert(1)&gt;"'));
});

// Hallazgo de la demo: Chrome resuelve 'es-AR' con ciclo de 12 h y SIN "p. m.": las 16:10 se veían "04:10".
test('hora usa 24 h en horario de Argentina', () => {
  const DonaTrack = cargarDonaTrack();
  const texto = DonaTrack.hora('2026-11-24T19:10:14Z'); // 16:10:14 en Buenos Aires
  assert.match(texto, /16:10:14/);
  assert.match(texto, /24\/11\/(20)?26/);
  assert.doesNotMatch(texto, /04:10/);
});

test('horaCorta da sólo la hora en 24 h', () => {
  assert.equal(cargarDonaTrack().horaCorta(new Date('2026-11-24T19:10:14Z')), '16:10:14');
});

test('icono conserva el emoji y un título normal', () => {
  const icono = cargarDonaTrack().icono('🚚', 'Camión AE123BC');
  assert.ok(icono.html.includes('aria-label="Camión AE123BC"'));
  assert.ok(icono.html.includes('🚚'));
});

// Aviso en vivo de notificaciones: decide si la última no leída merece un toast.
const NOTI = (id, creadaEn) => ({ cantidad: 1, ultima: { id, asunto: 'Asunto ' + id, mensaje: 'm', creadaEn } });

test('avisoNuevo no avisa la primera vez: lo que ya estaba no es novedad', () => {
  assert.equal(cargarDonaTrack().avisoNuevo(NOTI('a', '2026-12-09T12:00:00Z'), null), null);
});

test('avisoNuevo avisa una notificación más nueva que la última vista', () => {
  const vista = { id: 'a', creadaEn: '2026-12-09T12:00:00Z' };
  const aviso = cargarDonaTrack().avisoNuevo(NOTI('b', '2026-12-09T12:05:00Z'), vista);
  assert.equal(aviso.id, 'b');
  assert.equal(aviso.asunto, 'Asunto b');
});

test('avisoNuevo no repite la misma notificación', () => {
  const vista = { id: 'b', creadaEn: '2026-12-09T12:05:00Z' };
  assert.equal(cargarDonaTrack().avisoNuevo(NOTI('b', '2026-12-09T12:05:00Z'), vista), null);
});

test('avisoNuevo no avisa una más vieja (pasa al marcar como leída la última)', () => {
  const vista = { id: 'b', creadaEn: '2026-12-09T12:05:00Z' };
  assert.equal(cargarDonaTrack().avisoNuevo(NOTI('a', '2026-12-09T12:00:00Z'), vista), null);
});

test('avisoNuevo tolera respuestas vacías o sin última', () => {
  const D = cargarDonaTrack();
  const vista = { id: 'a', creadaEn: '2026-12-09T12:00:00Z' };
  assert.equal(D.avisoNuevo(null, vista), null);
  assert.equal(D.avisoNuevo({ cantidad: 0 }, vista), null);
});

// Seguimiento: cuánto del viaje lleva hecho y a qué hora llega, con lo que ya trae la ruta (sede, paradas,
// posición e inicio). Velocidad promedio desde que salió: sirve igual para los camiones reales.
function rutaDePrueba(posicion, registradaEn) {
  return {
    iniciadaEn: '2026-12-10T12:00:00Z',
    deposito: { latitud: -34.60, longitud: -58.40 },
    paradas: [{ orden: 1, latitud: -34.60, longitud: -58.00 }],
    ultimaPosicion: posicion && { latitud: posicion[0], longitud: posicion[1], velocidadKmh: 36, registradaEn },
  };
}

test('viaje: a mitad de camino en dos días, llega en otros dos', () => {
  const v = cargarDonaTrack().viaje(rutaDePrueba([-34.60, -58.20], '2026-12-12T12:00:00Z'));
  assert.ok(Math.abs(v.avance - 0.5) < 0.01, 'avance ' + v.avance);
  assert.equal(v.llego, false);
  assert.ok(Math.abs(v.llegada.getTime() - Date.parse('2026-12-14T12:00:00Z')) < 60 * 60 * 1000, 'llegada ' + v.llegada.toISOString());
});

test('viaje: en la puerta de la entidad ya llegó y no estima nada', () => {
  const v = cargarDonaTrack().viaje(rutaDePrueba([-34.60, -58.00], '2026-12-15T12:00:00Z'));
  assert.equal(v.llego, true);
  assert.equal(v.avance, 1);
  assert.equal(v.llegada, null);
});

test('viaje: recién salido o sin señal GPS no inventa una hora de llegada', () => {
  const DonaTrack = cargarDonaTrack();
  assert.equal(DonaTrack.viaje(rutaDePrueba([-34.60, -58.40], '2026-12-10T12:05:00Z')).llegada, null);
  assert.equal(DonaTrack.viaje(rutaDePrueba(null)), null);
});

test('diaYHora da día, mes y hora en 24 h de Argentina', () => {
  assert.equal(cargarDonaTrack().diaYHora(new Date('2026-12-15T19:30:00Z')), '15/12 16:30');
});

test('viaje: con llegada informada por Logística usa esa fecha y el avance por tiempo, aunque el camión dé vueltas', () => {
  const r = rutaDePrueba([-34.59, -58.39], '2026-12-11T00:00:00Z'); // cerca de la sede, dando vueltas
  r.llegadaEstimada = '2026-12-15T12:00:00Z';
  const v = cargarDonaTrack().viaje(r);
  assert.equal(v.llego, false);
  assert.equal(v.llegada.toISOString(), '2026-12-15T12:00:00.000Z');
  assert.ok(Math.abs(v.avance - 0.1) < 0.001, 'avance ' + v.avance);
});
