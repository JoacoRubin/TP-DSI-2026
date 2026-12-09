/*
 * Portada: flujo animado de donaciones y simulador "Traela a una de nuestras sedes".
 * Todo es ilustrativo: no llama a ninguna API ni registra nada. Las sedes y las categorías vienen del HTML,
 * que el servidor arma con el catálogo real.
 */
(function () {
  'use strict';

  const reducido = matchMedia('(prefers-reduced-motion: reduce)').matches;
  const COLORES = ['#f5b800', '#e8553f', '#2f86e0', '#8b5cf6', '#db2777', '#b5854b', '#15803d', '#0891b2'];
  const color = i => COLORES[i % COLORES.length];

  /* ======================= flujo donantes → depósitos → entidades ======================= */
  function flujo() {
    const lienzo = document.getElementById('flujo-lienzo');
    if (!lienzo) return;
    const ctx = lienzo.getContext('2d');
    const globo = document.getElementById('flujo-globo');
    const SEDES = [...document.querySelectorAll('.flujo-depositos li')].map(li => ({
      nombre: li.dataset.nombre, barrio: li.dataset.barrio
    }));
    let W, H, donantes, depositos, entidades, paquetes = [], chispas = [], rot = 0, hover = -1;

    function medir() {
      const r = lienzo.getBoundingClientRect(), dpr = devicePixelRatio || 1;
      W = r.width; H = r.height; lienzo.width = W * dpr; lienzo.height = H * dpr; ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      donantes = Array.from({ length: 6 }, (_, i) => ({ x: 40, y: 34 + i * (H - 68) / 5, c: color(i) }));
      depositos = SEDES.map((s, i) => ({ ...s, i, x: W / 2, y: H * (i + 1) / (SEDES.length + 1), pulso: 0 }));
      entidades = Array.from({ length: 5 }, (_, i) => ({ x: W - 44, y: 44 + i * (H - 88) / 4, pulso: 0 }));
    }
    function curva(a, b, t) {
      const cx = a.x + (b.x - a.x) * .5, u = 1 - t;
      return { x: u * u * u * a.x + 3 * u * u * t * cx + 3 * u * t * t * cx + t * t * t * b.x,
               y: u * u * u * a.y + 3 * u * u * t * a.y + 3 * u * t * t * b.y + t * t * t * b.y };
    }
    function lanzar(dep, cat) {
      const d = donantes[Math.floor(Math.random() * donantes.length)];
      const deposito = depositos[dep === undefined ? Math.floor(Math.random() * depositos.length) : dep];
      paquetes.push({ tramo: 0, desde: d, hasta: deposito, deposito, t: 0, v: .006 + Math.random() * .004,
        c: cat === undefined ? color(Math.floor(Math.random() * 6)) : cat, espera: 0,
        destino: entidades[Math.floor(Math.random() * entidades.length)] });
    }
    function trazo(a, b, alfa, ancho) {
      ctx.beginPath(); ctx.moveTo(a.x, a.y);
      ctx.bezierCurveTo(a.x + (b.x - a.x) * .5, a.y, a.x + (b.x - a.x) * .5, b.y, b.x, b.y);
      ctx.strokeStyle = '#0b4a8b'; ctx.globalAlpha = alfa; ctx.lineWidth = ancho; ctx.setLineDash([4, 6]); ctx.stroke();
      ctx.setLineDash([]); ctx.globalAlpha = 1;
    }
    function nodo(x, y, r, relleno, borde) {
      ctx.beginPath(); ctx.arc(x, y, r, 0, Math.PI * 2); ctx.fillStyle = relleno; ctx.fill();
      if (borde) { ctx.lineWidth = 2; ctx.strokeStyle = borde; ctx.stroke(); }
    }
    function cuadro() {
      ctx.clearRect(0, 0, W, H);
      depositos.forEach(dep => {
        const activo = hover === dep.i, apagado = hover !== -1 && !activo;
        const alfa = activo ? .45 : apagado ? .05 : .12;
        donantes.forEach(d => trazo(d, dep, alfa, activo ? 2 : 1.5));
        entidades.forEach(e => trazo(dep, e, alfa, activo ? 2 : 1.5));
      });
      rot += reducido ? 0 : .01;
      depositos.forEach(dep => {
        const escala = hover === dep.i ? 1.12 : 1;
        if (dep.pulso > 0) { nodo(dep.x, dep.y, 34 + (1 - dep.pulso) * 24, 'rgba(11,74,139,' + dep.pulso * .25 + ')'); dep.pulso -= .03; }
        ctx.save(); ctx.translate(dep.x, dep.y); ctx.scale(escala, escala); ctx.rotate(dep.i % 2 ? -rot : rot);
        for (let k = 0; k < 6; k++) {
          ctx.beginPath(); ctx.arc(0, 0, 34, k * Math.PI / 3 + .12, (k + 1) * Math.PI / 3 - .12);
          ctx.strokeStyle = color(k); ctx.lineWidth = 5; ctx.lineCap = 'round'; ctx.stroke();
        }
        ctx.restore();
        nodo(dep.x, dep.y, 24 * escala, dep.i % 2 ? '#083766' : '#0b4a8b');
        ctx.fillStyle = '#fff'; ctx.textAlign = 'center'; ctx.font = '700 9px Bahnschrift, "Arial Narrow", sans-serif';
        const partes = dep.nombre.replace('Campus ', '').split(' ');
        ctx.fillText(partes[0].toUpperCase(), dep.x, dep.y - 1); ctx.fillText(partes.slice(1).join(' '), dep.x, dep.y + 10);
      });
      donantes.forEach(d => nodo(d.x, d.y, 9, '#fff', d.c));
      entidades.forEach(e => {
        if (e.pulso > 0) { nodo(e.x, e.y, 12 + (1 - e.pulso) * 20, 'rgba(245,184,0,' + e.pulso * .35 + ')'); e.pulso -= .025; }
        ctx.save(); ctx.translate(e.x, e.y); ctx.rotate(Math.PI / 4); ctx.fillStyle = '#fff'; ctx.strokeStyle = '#1c2430'; ctx.lineWidth = 2;
        ctx.beginPath(); ctx.rect(-8, -8, 16, 16); ctx.fill(); ctx.stroke(); ctx.restore();
      });
      for (const p of paquetes) {
        if (p.espera > 0) { p.espera--; continue; }
        p.t += p.v;
        if (p.t >= 1) {
          if (p.tramo === 0) { p.tramo = 1; p.desde = p.deposito; p.hasta = p.destino; p.t = 0; p.espera = 25; p.deposito.pulso = 1; }
          else {
            p.fin = true; p.destino.pulso = 1;
            for (let k = 0; k < 10; k++) chispas.push({ x: p.hasta.x, y: p.hasta.y, vx: (Math.random() - .5) * 3, vy: (Math.random() - .5) * 3, vida: 1, c: p.c });
          }
          continue;
        }
        const q = curva(p.desde, p.hasta, p.t);
        ctx.save(); ctx.translate(q.x, q.y); ctx.shadowColor = p.c; ctx.shadowBlur = 12; ctx.fillStyle = p.c;
        ctx.fillRect(-6, -6, 12, 12); ctx.restore();
      }
      paquetes = paquetes.filter(p => !p.fin);
      for (const s of chispas) { s.x += s.vx; s.y += s.vy; s.vida -= .03; ctx.globalAlpha = Math.max(0, s.vida); nodo(s.x, s.y, 2.5, s.c); }
      ctx.globalAlpha = 1; chispas = chispas.filter(s => s.vida > 0);
      if (!reducido) requestAnimationFrame(cuadro);
    }
    lienzo.addEventListener('mousemove', e => {
      const r = lienzo.getBoundingClientRect(), x = e.clientX - r.left, y = e.clientY - r.top;
      const cerca = depositos.find(d => Math.hypot(d.x - x, d.y - y) < 44);
      hover = cerca ? cerca.i : -1; lienzo.style.cursor = cerca ? 'pointer' : 'default';
      if (cerca) {
        globo.replaceChildren();
        const b = document.createElement('b'); b.textContent = 'Depósito ' + cerca.nombre;
        globo.append(b, document.createTextNode(cerca.barrio + ' · UTN FRBA'));
        globo.style.left = cerca.x + 'px'; globo.style.top = (cerca.y - 26) + 'px'; globo.style.opacity = 1;
      } else globo.style.opacity = 0;
    });
    lienzo.addEventListener('mouseleave', () => { hover = -1; globo.style.opacity = 0; });
    lienzo.addEventListener('click', () => { if (hover !== -1) for (let k = 0; k < 4; k++) setTimeout(() => lanzar(hover === -1 ? undefined : hover), k * 120); });

    medir();
    // medir() borra el canvas: con movimiento reducido no hay bucle que lo vuelva a pintar.
    addEventListener('resize', () => { medir(); if (reducido) cuadro(); });
    flujo.lanzar = lanzar;
    if (reducido) { cuadro(); return; }
    for (let i = 0; i < 6; i++) lanzar();
    setInterval(() => { if (!document.hidden) lanzar(); }, 650);
    requestAnimationFrame(cuadro);
  }

  /* ======================= simulador: el auto entra a la sede ======================= */
  function simulador() {
    const escena = document.getElementById('escena');
    if (!escena) return;
    const auto = document.getElementById('auto'), llevar = document.getElementById('llevar');
    const aviso = document.getElementById('te-esperamos');
    const sedes = {};
    document.querySelectorAll('.dato-sede').forEach(li => { sedes[li.dataset.deposito] = li.dataset; });
    const ordenSedes = Object.keys(sedes);
    let sede = ordenSedes[0], colorCaja = color(0), enCurso = false;

    // Patrón radiogroup de ARIA: una sola parada de Tab por grupo (tabindex itinerante) y flechas para elegir.
    function elegir(selector, alElegir) {
      const opciones = [...document.querySelectorAll(selector)];
      function marcar(b) {
        if (enCurso) return;
        opciones.forEach(x => { x.setAttribute('aria-checked', String(x === b)); x.tabIndex = x === b ? 0 : -1; });
        alElegir(b);
      }
      opciones.forEach((b, i) => {
        b.addEventListener('click', () => marcar(b));
        b.addEventListener('keydown', ev => {
          const paso = { ArrowRight: 1, ArrowDown: 1, ArrowLeft: -1, ArrowUp: -1 }[ev.key];
          let destino = paso ? opciones[(i + paso + opciones.length) % opciones.length]
            : ev.key === 'Home' ? opciones[0] : ev.key === 'End' ? opciones[opciones.length - 1] : null;
          if (!destino || enCurso) return;
          ev.preventDefault(); marcar(destino); destino.focus();
        });
      });
    }
    function ocupado(si) { // mientras anda el auto los radios no cambian: que se note
      document.querySelectorAll('.simulador [role=radiogroup]').forEach(g => g.setAttribute('aria-disabled', String(si)));
    }
    document.querySelectorAll('.chip-cat').forEach(b => b.style.setProperty('--color', color(+b.dataset.color)));
    elegir('.chip-cat', b => { colorCaja = color(+b.dataset.color); document.getElementById('caja-color').setAttribute('fill', colorCaja); });
    elegir('.op-sede', b => {
      sede = b.dataset.deposito;
      escena.dataset.sede = sede;
      document.getElementById('cartel-nombre').textContent = 'DEPÓSITO ' + sedes[sede].nombre.toUpperCase();
      document.getElementById('cartel-barrio').textContent = 'UTN FRBA · ' + sedes[sede].barrio.toUpperCase();
      document.querySelectorAll('.vista-sede').forEach(f => f.classList.toggle('activa', f.dataset.deposito === sede));
    });

    const esperar = ms => new Promise(r => setTimeout(r, reducido ? 0 : ms));
    function humo() {
      if (reducido) return;
      for (let k = 0; k < 6; k++) setTimeout(() => {
        const r = auto.getBoundingClientRect(), e = escena.getBoundingClientRect();
        const h = document.createElement('span'); h.className = 'humo';
        h.style.left = (r.left - e.left + 2) + 'px'; h.style.top = (r.top - e.top + 62 + Math.random() * 6) + 'px';
        escena.appendChild(h); setTimeout(() => h.remove(), 1000);
      }, k * 120);
    }
    function confeti() {
      if (reducido) return;
      const lienzo = document.getElementById('confeti'), c = lienzo.getContext('2d');
      const r = escena.getBoundingClientRect(); lienzo.width = r.width; lienzo.height = r.height;
      const destino = parseFloat(getComputedStyle(escena).getPropertyValue('--destino')) / 100;
      const piezas = Array.from({ length: 110 }, () => ({ x: r.width * destino + 30, y: r.height * .55,
        vx: (Math.random() - .7) * 9, vy: -Math.random() * 10 - 3, a: Math.random() * 6, va: (Math.random() - .5) * .3,
        c: Math.random() < .55 ? colorCaja : color(Math.floor(Math.random() * 6)), w: 6 + Math.random() * 6 }));
      let vida = 0;
      (function cae() {
        c.clearRect(0, 0, lienzo.width, lienzo.height);
        piezas.forEach(p => { p.vy += .25; p.x += p.vx; p.y += p.vy; p.a += p.va;
          c.save(); c.translate(p.x, p.y); c.rotate(p.a); c.fillStyle = p.c; c.fillRect(-p.w / 2, -3, p.w, 6); c.restore(); });
        if (++vida < 130) requestAnimationFrame(cae); else c.clearRect(0, 0, lienzo.width, lienzo.height);
      })();
    }

    llevar.addEventListener('click', async () => {
      if (enCurso) return;
      // aria-disabled y no disabled: deshabilitar el botón que tiene el foco lo manda al <body>.
      enCurso = true; llevar.setAttribute('aria-disabled', 'true'); ocupado(true);
      escena.classList.add('arrancando'); humo();
      await esperar(800);
      escena.classList.remove('arrancando'); escena.classList.add('andando');
      await esperar(2000);
      escena.classList.add('llego');
      await esperar(1000);
      confeti();
      if (flujo.lanzar) flujo.lanzar(Math.max(0, ordenSedes.indexOf(sede)), colorCaja);
      await esperar(500);
      document.getElementById('espera-sede').textContent = sedes[sede].nombre;
      document.getElementById('espera-direccion').textContent = sedes[sede].direccion + ', ' + sedes[sede].barrio;
      aviso.hidden = false;
      aviso.querySelector('h3').focus(); // con scroll: el foco tiene que quedar a la vista
    });

    document.getElementById('otra-vez').addEventListener('click', () => {
      aviso.hidden = true;
      auto.style.transition = 'none'; auto.style.opacity = '0';
      escena.classList.remove('andando', 'llego');
      requestAnimationFrame(() => requestAnimationFrame(() => { auto.style.transition = ''; auto.style.opacity = ''; }));
      enCurso = false; llevar.removeAttribute('aria-disabled'); ocupado(false); llevar.focus();
    });
  }

  document.addEventListener('DOMContentLoaded', () => { flujo(); simulador(); });
})();
