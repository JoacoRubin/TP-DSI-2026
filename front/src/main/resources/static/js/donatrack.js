/*
 * DonaTrack — comportamiento progresivo. Todas las páginas funcionan sin JavaScript;
 * esto agrega: menú móvil, toasts, loaders, confirmaciones accesibles, mapas y polling.
 */
(function () {
  'use strict';

  const DonaTrack = {};
  window.DonaTrack = DonaTrack;

  // ------------------------------------------------------------------ CSRF para fetch
  DonaTrack.csrf = function () {
    const token = document.querySelector('meta[name="_csrf"]');
    const header = document.querySelector('meta[name="_csrf_header"]');
    return token && header ? { [header.content]: token.content } : {};
  };

  DonaTrack.json = async function (url, opciones) {
    const r = await fetch(url, Object.assign({ headers: { 'Accept': 'application/json' }, credentials: 'same-origin' }, opciones || {}));
    if (r.status === 401 || r.redirected) { window.location.href = '/login?expirada'; return null; }
    if (!r.ok) { throw new Error('Error ' + r.status); }
    return r.json();
  };

  // ------------------------------------------------------------------ toasts
  /** enlace opcional: { href, texto } (por ejemplo "Ver" en el aviso de una notificación). */
  DonaTrack.toast = function (mensaje, tipo, enlace) {
    const zona = document.querySelector('.toasts');
    if (!zona) return;
    const t = document.createElement('div');
    t.className = 'toast ' + (tipo || '');
    t.innerHTML = '<span></span><button type="button" aria-label="Cerrar aviso">×</button>';
    t.querySelector('span').textContent = mensaje;
    if (enlace) {
      const a = document.createElement('a');
      a.href = enlace.href;
      a.textContent = enlace.texto;
      t.querySelector('span').after(a);
    }
    zona.appendChild(t);
    programarCierre(t);
  };

  function programarCierre(t) {
    const cerrar = () => t.remove();
    t.querySelector('button')?.addEventListener('click', cerrar);
    // Los errores quedan visibles hasta que se cierran (el usuario debe poder leerlos).
    if (!t.classList.contains('error')) setTimeout(cerrar, 6000);
  }

  // ------------------------------------------------------------------ inicialización
  document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('.toast').forEach(t => {
      if (!t.querySelector('button')) {
        const b = document.createElement('button');
        b.type = 'button'; b.setAttribute('aria-label', 'Cerrar aviso'); b.textContent = '×';
        t.appendChild(b);
      }
      programarCierre(t);
    });

    // Menú móvil
    const boton = document.querySelector('.menu-boton');
    const nav = document.getElementById('navegacion');
    if (boton && nav) {
      boton.addEventListener('click', () => {
        const abierto = nav.classList.toggle('abierto');
        boton.setAttribute('aria-expanded', String(abierto));
      });
      document.addEventListener('keydown', e => {
        if (e.key === 'Escape' && nav.classList.contains('abierto')) {
          nav.classList.remove('abierto'); boton.setAttribute('aria-expanded', 'false'); boton.focus();
        }
      });
    }

    // Botones de impresión (la CSP no permite onclick en línea)
    document.querySelectorAll('[data-imprimir]').forEach(b => b.addEventListener('click', () => window.print()));
    if (history.length > 1) {
      document.querySelectorAll('[data-volver]').forEach(b => { b.hidden = false; b.addEventListener('click', () => history.back()); });
    }
    marcarErroresDeCampos();

    // Marca el enlace de la sección actual
    document.querySelectorAll('.nav a[href]').forEach(a => {
      const href = a.getAttribute('href');
      if (href !== '/' && window.location.pathname.startsWith(href)) a.setAttribute('aria-current', 'page');
    });

    // Loader en envíos: sólo aparece si la respuesta tarda más de 300 ms
    document.querySelectorAll('form').forEach(f => f.addEventListener('submit', () => {
      const b = f.querySelector('button[type=submit], button:not([type])');
      if (!b) return;
      setTimeout(() => {
        b.classList.add('cargando'); b.setAttribute('aria-busy', 'true'); b.disabled = true;
      }, 300);
    }));

    // Confirmaciones con <dialog> accesible (en lugar de window.confirm)
    // En el celular el texto nativo del input de archivo no entra ("Si…os"): se muestra el nombre completo debajo.
  // Por delegación, así también anda con los campos que se agregan después (bienes de una donación).
  document.addEventListener('change', e => {
    const input = e.target;
    if (!input.matches || !input.matches('input[type=file]')) return;
    let texto = input.nextElementSibling;
    if (!texto || !texto.classList.contains('archivo-elegido')) {
      texto = document.createElement('span');
      texto.className = 'archivo-elegido';
      texto.setAttribute('aria-hidden', 'true'); // el lector ya anuncia el archivo elegido en el propio input
      input.after(texto);
    }
    const nombres = [...input.files].map(f => f.name);
    texto.textContent = nombres.length === 0 ? 'Ningún archivo elegido'
        : nombres.length === 1 ? nombres[0] : nombres.length + ' archivos: ' + nombres.join(', ');
  });

  // Ayudas emergentes (.tip): Escape las cierra sin mover el foco; vuelven al salir del ícono (WCAG 1.4.13).
  document.addEventListener('keydown', e => {
    if (e.key === 'Escape') document.querySelectorAll('.tip').forEach(t => t.classList.add('cerrado'));
  });
  ['focusout', 'mouseout'].forEach(tipo => document.addEventListener(tipo, e => {
    const tip = e.target.closest && e.target.closest('.tip');
    if (tip) tip.classList.remove('cerrado');
  }));

  const dialogo = document.getElementById('confirmacion');
    document.querySelectorAll('form[data-confirmar]').forEach(f => f.addEventListener('submit', e => {
      if (f.dataset.confirmado === 'si' || !dialogo || !dialogo.showModal) return;
      e.preventDefault();
      dialogo.querySelector('[data-mensaje]').textContent = f.dataset.confirmar;
      dialogo.showModal();
      dialogo.querySelector('[data-aceptar]').onclick = () => { f.dataset.confirmado = 'si'; dialogo.close(); f.requestSubmit(); };
      dialogo.querySelector('[data-cancelar]').onclick = () => dialogo.close();
    }));

    // Notificaciones: contador de no leídas y aviso en vivo de las nuevas (sin recargar la página).
    const badge = document.getElementById('no-leidas');
    if (badge) {
      const CLAVE = 'donatrack.ultimaNotificacion';
      const consultar = () => DonaTrack.json('/front-api/notificaciones/no-leidas').then(r => {
        if (!r) return;
        badge.hidden = !(r.cantidad > 0);
        badge.textContent = r.cantidad > 0 ? r.cantidad : '';
        if (r.cantidad > 0) badge.setAttribute('aria-label', r.cantidad + ' sin leer');
        let vista = null;
        try { vista = JSON.parse(sessionStorage.getItem(CLAVE)); } catch (e) { vista = null; }
        const aviso = DonaTrack.avisoNuevo(r, vista);
        if (aviso) DonaTrack.toast('🔔 ' + aviso.asunto, 'info', { href: '/notificaciones', texto: 'Ver' });
        if (r.ultima && (!vista || new Date(r.ultima.creadaEn) > new Date(vista.creadaEn))) {
          sessionStorage.setItem(CLAVE, JSON.stringify({ id: r.ultima.id, creadaEn: r.ultima.creadaEn }));
        } else if (!vista) {
          sessionStorage.setItem(CLAVE, JSON.stringify({ id: null, creadaEn: new Date(0).toISOString() }));
        }
      }).catch(() => {});
      consultar();
      // Cada 15 s, sólo con la pestaña visible; al volver a ella, consulta en el momento.
      setInterval(() => { if (!document.hidden) consultar(); }, 15000);
      document.addEventListener('visibilitychange', () => { if (!document.hidden) consultar(); });
    }
  });

  /**
   * Decide si la última notificación no leída merece un aviso: sólo si es MÁS NUEVA que la última vista.
   * La primera vez (vista == null) no avisa: lo que ya estaba no es novedad. Tampoco avisa una más vieja,
   * que aparece como "última no leída" al marcar como leída la más reciente.
   */
  DonaTrack.avisoNuevo = function (respuesta, vista) {
    const ultima = respuesta && respuesta.ultima;
    if (!ultima || !vista) return null;
    if (ultima.id === vista.id) return null;
    return new Date(ultima.creadaEn) > new Date(vista.creadaEn) ? ultima : null;
  };

  // ------------------------------------------------------------------ mapas (Leaflet)
  const ORIGEN = [-34.5986, -58.4202]; // centro inicial del mapa (sede Medrano); las rutas salen del depósito de cada camión

  DonaTrack.mapa = function (id, centro, zoom) {
    const m = L.map(id, { scrollWheelZoom: false }).setView(centro || ORIGEN, zoom || 10);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19, attribution: '&copy; colaboradores de OpenStreetMap'
    }).addTo(m);
    return m;
  };

  DonaTrack.icono = function (emoji, titulo) {
    return L.divIcon({
      className: '', iconSize: [36, 36], iconAnchor: [18, 18],
      // titulo puede traer datos de usuario (razón social): SIEMPRE escapado.
      html: '<div role="img" aria-label="' + DonaTrack.escapar(titulo) + '" style="font-size:26px;line-height:36px;text-align:center;filter:drop-shadow(0 1px 2px rgba(0,0,0,.4))">' + DonaTrack.escapar(emoji) + '</div>'
    });
  };

  DonaTrack.escapar = function (s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
  };

  // 'es-AR' resuelve a 12 h y Chrome omite "p. m.": las 16:10 salían "04:10". Siempre 24 h y hora argentina
  // (la misma zona que usa el servidor), sin depender de cómo esté configurado el dispositivo.
  const ZONA = 'America/Argentina/Buenos_Aires';

  DonaTrack.hora = function (iso) {
    if (!iso) return 'sin datos';
    return new Date(iso).toLocaleString('es-AR', { dateStyle: 'short', timeStyle: 'medium', hourCycle: 'h23', timeZone: ZONA });
  };

  DonaTrack.horaCorta = function (fecha) {
    return new Date(fecha).toLocaleTimeString('es-AR', { hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23', timeZone: ZONA });
  };

  DonaTrack.diaYHora = function (fecha) {
    const partes = {};
    new Intl.DateTimeFormat('es-AR', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit', hourCycle: 'h23', timeZone: ZONA })
      .formatToParts(new Date(fecha)).forEach(p => { partes[p.type] = p.value; });
    return partes.day + '/' + partes.month + ' ' + partes.hour + ':' + partes.minute;
  };

  function kmEntre(a, b) { // distancia en línea recta (haversine)
    const rad = Math.PI / 180;
    const dLat = (b[0] - a[0]) * rad;
    const dLon = (b[1] - a[1]) * rad;
    const h = Math.sin(dLat / 2) ** 2 + Math.cos(a[0] * rad) * Math.cos(b[0] * rad) * Math.sin(dLon / 2) ** 2;
    return 2 * 6371 * Math.asin(Math.sqrt(h));
  }

  /**
   * Cuánto del viaje lleva hecho el camión y a qué hora llegaría a su última parada visible, con su velocidad
   * promedio desde que salió. Recién salido no estima (no hay de dónde sacar un promedio); en la puerta, ya llegó.
   * @return {{avance: number, llego: boolean, llegada: Date|null}|null} null sin señal GPS
   */
  DonaTrack.viaje = function (r) {
    if (!r.ultimaPosicion || !r.deposito || !r.paradas || !r.paradas.length) return null;
    const camino = [[r.deposito.latitud, r.deposito.longitud]]
      .concat(r.paradas.slice().sort((a, b) => a.orden - b.orden).map(p => [p.latitud, p.longitud]));
    let total = 0;
    for (let i = 1; i < camino.length; i++) total += kmEntre(camino[i - 1], camino[i]);
    const restante = kmEntre([r.ultimaPosicion.latitud, r.ultimaPosicion.longitud], camino[camino.length - 1]);
    if (restante < 0.15) return { avance: 1, llego: true, llegada: null };
    const inicio = Date.parse(r.iniciadaEn);
    const transcurrido = Date.parse(r.ultimaPosicion.registradaEn) - inicio;
    if (r.llegadaEstimada) { // la informó Logística: manda esa fecha, y el avance va por tiempo
      const llegada = new Date(r.llegadaEstimada);
      const duracion = llegada.getTime() - inicio;
      return { avance: duracion > 0 ? Math.min(1, Math.max(0, transcurrido / duracion)) : 0, llego: false, llegada };
    }
    const avance = total > 0 ? Math.min(1, Math.max(0, (total - restante) / total)) : 0;
    const llegada = avance >= 0.02 && transcurrido > 0 ? new Date(inicio + transcurrido / avance) : null;
    return { avance, llego: false, llegada };
  };

  /**
   * Dibuja rutas con camión, paradas y recorrido. Devuelve una función de actualización
   * para usar con polling (no recrea el mapa: mueve marcadores).
   */
  DonaTrack.rutasEnMapa = function (mapa) {
    const capa = L.layerGroup().addTo(mapa);
    let primeraVez = true;
    return function (rutas) {
      capa.clearLayers();
      const puntos = [];
      (rutas || []).forEach(r => {
        (r.paradas || []).forEach(p => {
          const propia = (p.entregas || []).some(e => e.propia);
          L.marker([p.latitud, p.longitud], { icon: DonaTrack.icono(propia ? '🏠' : '📍', 'Parada ' + p.orden) })
            .bindPopup('<strong>' + DonaTrack.escapar(p.entidadNombre) + '</strong><br>' + DonaTrack.escapar(p.direccion)
              + '<br>Parada ' + p.orden + ' · ' + (p.entregas || []).length + ' entrega(s)')
            .addTo(capa);
          puntos.push([p.latitud, p.longitud]);
        });
        if (r.recorrido && r.recorrido.length > 1) {
          L.polyline(r.recorrido, { color: '#0b4a8b', weight: 4, opacity: .7 }).addTo(capa);
        }
        if (r.ultimaPosicion) {
          const pos = [r.ultimaPosicion.latitud, r.ultimaPosicion.longitud];
          L.marker(pos, { icon: DonaTrack.icono('🚚', 'Camión ' + r.patente), zIndexOffset: 1000 })
            .bindPopup('<strong>Camión ' + DonaTrack.escapar(r.patente) + '</strong><br>Velocidad: '
              + Math.round(r.ultimaPosicion.velocidadKmh) + ' km/h<br>Última actualización: ' + DonaTrack.hora(r.ultimaPosicion.registradaEn))
            .addTo(capa);
          puntos.push(pos);
        }
      });
      if (primeraVez && puntos.length) { mapa.fitBounds(puntos, { padding: [40, 40], maxZoom: 13 }); primeraVez = false; }
    };
  };

  /** Polling con pausa automática cuando la pestaña no está visible (ahorra batería y red). */
  DonaTrack.polling = function (url, cada, alRecibir) {
    let temporizador;
    async function ciclo() {
      try { const datos = await DonaTrack.json(url); if (datos) alRecibir(datos); }
      catch (e) { console.warn('Polling', e); }
      if (!document.hidden) temporizador = setTimeout(ciclo, cada);
    }
    document.addEventListener('visibilitychange', () => { clearTimeout(temporizador); if (!document.hidden) ciclo(); });
    ciclo();
  };

  // ------------------------------------------------------------------ errores por campo (WCAG 3.3.1 y 3.3.3)
  /** Marca los campos que rechazó el servicio: aria-invalid, mensaje asociado con aria-describedby y foco en el primero. */
  function marcarErroresDeCampos() {
    const lista = document.getElementById('errores-campos');
    if (!lista) return;
    let primero = null;
    lista.querySelectorAll('li[data-campo]').forEach(li => {
      const nombre = li.dataset.campo;
      const campo = document.querySelector('main [name="' + CSS.escape(nombre) + '"]');
      if (!campo) return;
      const marcado = campo.type === 'hidden' ? null : campo; // la ubicación del mapa: el mensaje va igual
      const mensaje = document.createElement('p');
      mensaje.className = 'error-campo';
      mensaje.id = 'error-' + nombre;
      mensaje.textContent = li.textContent;
      const junto = campo.closest('.campo, .check, fieldset') || campo.parentElement;
      junto.appendChild(mensaje);
      if (marcado) {
        marcado.setAttribute('aria-invalid', 'true');
        const previo = marcado.getAttribute('aria-describedby');
        marcado.setAttribute('aria-describedby', (previo ? previo + ' ' : '') + mensaje.id);
        marcado.addEventListener('input', () => marcado.removeAttribute('aria-invalid'), { once: true });
        if (!primero) primero = marcado;
      }
    });
    if (primero) primero.focus();
  }

  // ------------------------------------------------------------------ selector de ubicación (registro de entidades)
  DonaTrack.selectorUbicacion = function (idMapa, idLat, idLng) {
    const lat = document.getElementById(idLat), lng = document.getElementById(idLng);
    const inicial = lat.value && lng.value ? [parseFloat(lat.value), parseFloat(lng.value)] : ORIGEN;
    const m = DonaTrack.mapa(idMapa, inicial, lat.value ? 15 : 11);
    let marcador = lat.value ? L.marker(inicial, { draggable: true }).addTo(m) : null;
    function fijar(p) {
      lat.value = p.lat.toFixed(6); lng.value = p.lng.toFixed(6);
      if (!marcador) { marcador = L.marker(p, { draggable: true }).addTo(m); marcador.on('dragend', ev => fijar(ev.target.getLatLng())); }
      else marcador.setLatLng(p);
      document.getElementById(idMapa + '-estado').textContent = 'Ubicación seleccionada: ' + lat.value + ', ' + lng.value;
    }
    if (marcador) marcador.on('dragend', ev => fijar(ev.target.getLatLng()));
    m.on('click', ev => fijar(ev.latlng));
    // Sin mouse (WCAG 2.1.1): el mapa se mueve con las flechas y se marca la mira del centro, con Enter o con el botón.
    const contenedor = document.getElementById(idMapa);
    contenedor.addEventListener('keydown', ev => {
      if (ev.key === 'Enter' && ev.target === contenedor) { ev.preventDefault(); fijar(m.getCenter()); }
    });
    document.querySelectorAll('[data-ubicar-centro="' + idMapa + '"]')
      .forEach(b => b.addEventListener('click', () => fijar(m.getCenter())));
  };
})();
