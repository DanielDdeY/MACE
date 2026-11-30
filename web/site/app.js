// Web de MACE: interruptor de tema, pestañas de capturas, sistema del visitante y estado de descargas.
// Todo ocurre en el navegador. El estado sale de /releases.json (mismo servidor); no se consulta
// la API de GitHub ni se envía nada a terceros.
(function () {
  'use strict';

  var root = document.documentElement;
  var PLATAFORMAS = ['windows', 'linux', 'macos'];
  var NOMBRES = { windows: 'Windows', linux: 'Linux', macos: 'macOS' };
  var ESTADOS = {
    publicado: 'Publicado',
    pruebas: 'En pruebas',
    planificado: 'En planificación',
    'no-previsto': 'No previsto'
  };
  // Solo se enlazan instaladores de las releases del repositorio oficial.
  var URL_PERMITIDA = /^https:\/\/github\.com\/DanielDdeY\/MACE\/releases\/download\/[A-Za-z0-9._\-\/%]+$/;
  var SHA256 = /^[A-Fa-f0-9]{64}$/;

  // ---- Tema ----
  function prefiereClaro() {
    return window.matchMedia && window.matchMedia('(prefers-color-scheme: light)').matches;
  }
  function temaClaroActivo() {
    var forzado = root.getAttribute('data-theme');
    if (forzado) return forzado === 'light';
    return prefiereClaro();
  }
  function iniciarTema() {
    var boton = document.getElementById('theme-switch');
    if (!boton) return;
    function pintar() { boton.setAttribute('aria-checked', temaClaroActivo() ? 'true' : 'false'); }
    boton.hidden = false;
    pintar();
    boton.addEventListener('click', function () {
      var claro = !temaClaroActivo();
      root.setAttribute('data-theme', claro ? 'light' : 'dark');
      try { window.localStorage.setItem('mace-tema', claro ? 'claro' : 'oscuro'); } catch (e) { /* sin almacenamiento */ }
      pintar();
    });
    if (window.matchMedia) {
      var consulta = window.matchMedia('(prefers-color-scheme: light)');
      var alCambiar = function () { if (!root.getAttribute('data-theme')) pintar(); };
      if (consulta.addEventListener) consulta.addEventListener('change', alCambiar);
      else if (consulta.addListener) consulta.addListener(alCambiar);
    }
  }

  // ---- Pestañas de capturas ----
  function iniciarPestanas() {
    var lista = document.querySelector('[role="tablist"]');
    if (!lista) return;
    var pestanas = Array.prototype.slice.call(lista.querySelectorAll('[role="tab"]'));
    var paneles = pestanas.map(function (p) { return document.getElementById(p.getAttribute('aria-controls')); });

    function elegir(indice, enfocar) {
      pestanas.forEach(function (p, i) {
        var activa = i === indice;
        p.setAttribute('aria-selected', activa ? 'true' : 'false');
        p.tabIndex = activa ? 0 : -1;
        if (paneles[i]) paneles[i].hidden = !activa;
      });
      if (enfocar) pestanas[indice].focus();
    }

    pestanas.forEach(function (p, i) {
      p.addEventListener('click', function () { elegir(i, false); });
      p.addEventListener('keydown', function (e) {
        var destino = null;
        if (e.key === 'ArrowRight') destino = (i + 1) % pestanas.length;
        else if (e.key === 'ArrowLeft') destino = (i - 1 + pestanas.length) % pestanas.length;
        else if (e.key === 'Home') destino = 0;
        else if (e.key === 'End') destino = pestanas.length - 1;
        if (destino !== null) { e.preventDefault(); elegir(destino, true); }
      });
    });
    lista.hidden = false;
    elegir(0, false);
  }

  // ---- Sistema del visitante (solo en el navegador) ----
  function detectarSistema() {
    var ua = navigator.userAgent || '';
    var plataforma = (navigator.userAgentData && navigator.userAgentData.platform) || navigator.platform || '';
    if (/android/i.test(ua) || /iphone|ipad|ipod/i.test(ua)) return 'movil';
    if (/win/i.test(plataforma) || /windows/i.test(ua)) return 'windows';
    if (/mac/i.test(plataforma) || /mac os x/i.test(ua)) {
      // Un iPad moderno se presenta como Mac pero tiene pantalla táctil.
      return navigator.maxTouchPoints > 1 ? 'movil' : 'macos';
    }
    if (/linux|x11|cros/i.test(plataforma + ' ' + ua)) return 'linux';
    return null;
  }

  function marcarSistema(sistema) {
    if (!sistema || sistema === 'movil') return;
    var elementos = document.querySelectorAll('[data-os="' + sistema + '"]');
    Array.prototype.forEach.call(elementos, function (el) {
      el.classList.add('is-you');
      var etiqueta = el.querySelector('.you-tag');
      if (etiqueta) etiqueta.hidden = false;
    });
  }

  // ---- Estado de descargas ----
  function descargaValida(info) {
    return info && info.estado === 'publicado' && typeof info.url === 'string' && URL_PERMITIDA.test(info.url);
  }

  function texto(etiqueta, contenido, clase) {
    var el = document.createElement(etiqueta);
    el.textContent = contenido;
    if (clase) el.className = clase;
    return el;
  }

  function aplicarPlataforma(clave, info) {
    if (!info || !Object.prototype.hasOwnProperty.call(ESTADOS, info.estado)) return;
    var publicada = descargaValida(info);
    // Si dice «publicado» pero el enlace no es de una release oficial, no se ofrece descarga.
    var estado = info.estado === 'publicado' && !publicada ? 'pruebas' : info.estado;
    var elementos = document.querySelectorAll('[data-os="' + clave + '"]');
    Array.prototype.forEach.call(elementos, function (el) {
      el.setAttribute('data-estado', estado);
      var etiqueta = el.querySelector('[data-estado-texto]');
      if (etiqueta) etiqueta.textContent = ESTADOS[estado];
    });
    if (!publicada) return;

    var fila = document.querySelector('.platform[data-os="' + clave + '"]');
    if (!fila) return;
    Array.prototype.forEach.call(fila.querySelectorAll('[data-pendiente]'), function (el) { el.hidden = true; });

    var archivo = typeof info.archivo === 'string' && info.archivo ? info.archivo : 'el instalador';
    var accion = fila.querySelector('[data-accion]');
    if (accion) {
      accion.textContent = '';
      var enlace = texto('a', 'Descargar ' + archivo, 'button');
      enlace.href = info.url;
      accion.appendChild(enlace);
    }

    var meta = fila.querySelector('[data-descarga]');
    if (meta) {
      meta.textContent = '';
      var partes = [];
      if (typeof info.version === 'string' && info.version) partes.push('Versión ' + info.version);
      if (typeof info.tamano === 'string' && info.tamano) partes.push(info.tamano);
      if (partes.length) meta.appendChild(texto('p', partes.join(', ') + '.'));
      if (typeof info.sha256 === 'string' && SHA256.test(info.sha256)) {
        meta.appendChild(texto('p', 'Comprueba el SHA-256 antes de ejecutarlo:'));
        meta.appendChild(texto('code', info.sha256.toLowerCase()));
      }
      meta.hidden = !meta.childNodes.length;
    }
  }

  function actualizarPortada(datos, sistema) {
    var nota = document.getElementById('readout-note');
    var cta = document.getElementById('hero-cta');
    if (sistema === 'movil') {
      if (nota) nota.textContent = 'MACE es una aplicación de escritorio. Abre esta página en tu PC para descargarla.';
      return;
    }
    var info = datos && sistema ? datos.plataformas[sistema] : null;
    if (cta && descargaValida(info)) {
      cta.textContent = 'Descargar para ' + NOMBRES[sistema];
      cta.href = info.url;
      if (nota) nota.textContent = 'También puedes ver todas las opciones en Descargas.';
    }
  }

  function cargarEstado(sistema) {
    if (!window.fetch) return;
    window.fetch('/releases.json', { cache: 'no-cache', credentials: 'omit' })
      .then(function (r) { return r.ok ? r.json() : null; })
      .then(function (datos) {
        if (!datos || typeof datos !== 'object' || !datos.plataformas) {
          actualizarPortada(null, sistema);
          return;
        }
        PLATAFORMAS.forEach(function (clave) { aplicarPlataforma(clave, datos.plataformas[clave]); });
        actualizarPortada(datos, sistema);
      })
      .catch(function () { actualizarPortada(null, sistema); });
  }

  function iniciar() {
    iniciarTema();
    iniciarPestanas();
    var sistema = detectarSistema();
    marcarSistema(sistema);
    cargarEstado(sistema);
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', iniciar);
  else iniciar();
})();
