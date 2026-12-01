// Web de MACE: interruptor de tema, pestañas de capturas, sistema del visitante y estado de descargas.
// Todo ocurre en el navegador. El estado sale de /releases.json (mismo servidor); no se consulta
// la API de GitHub ni se envía nada a terceros.
(function () {
  'use strict';

  var root = document.documentElement;
  var PLATAFORMAS = ['windows', 'linux'];
  var NOMBRES = { windows: 'Windows', linux: 'Linux' };
  var ESTADOS = {
    publicado: 'Publicado',
    pruebas: 'En pruebas',
    planificado: 'En planificación'
  };
  // Solo se enlazan archivos de las releases del repositorio oficial.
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
      return navigator.maxTouchPoints > 1 ? 'movil' : 'otro';
    }
    if (/cros/i.test(plataforma + ' ' + ua)) return 'otro';
    if (/linux|x11/i.test(plataforma + ' ' + ua)) return 'linux';
    return 'otro';
  }

  function marcarSistema(sistema) {
    if (PLATAFORMAS.indexOf(sistema) < 0) return;
    var elementos = document.querySelectorAll('[data-os="' + sistema + '"]');
    Array.prototype.forEach.call(elementos, function (el) {
      el.classList.add('is-you');
      var etiqueta = el.querySelector('.you-tag');
      if (etiqueta) etiqueta.hidden = false;
    });
  }

  // ---- Estado de descargas ----
  function texto(etiqueta, contenido, clase) {
    var el = document.createElement(etiqueta);
    el.textContent = contenido;
    if (clase) el.className = clase;
    return el;
  }

  function cadena(valor) {
    return typeof valor === 'string' && valor ? valor : '';
  }

  // Archivos con enlace válido. Admite la lista «descargas» o los campos sueltos de una sola descarga.
  function descargasDe(info) {
    if (!info) return [];
    var lista = Array.isArray(info.descargas) ? info.descargas : [info];
    return lista.filter(function (d) {
      return d && typeof d.url === 'string' && URL_PERMITIDA.test(d.url);
    });
  }

  function publicada(info) {
    return !!info && info.estado === 'publicado' && descargasDe(info).length > 0;
  }

  function aplicarPlataforma(clave, info, version) {
    if (!info || !Object.prototype.hasOwnProperty.call(ESTADOS, info.estado)) return;
    var lista = descargasDe(info);
    // Si dice «publicado» pero ningún enlace es de una release oficial, no se ofrece descarga.
    var estado = info.estado === 'publicado' && !lista.length ? 'pruebas' : info.estado;
    var elementos = document.querySelectorAll('[data-os="' + clave + '"]');
    Array.prototype.forEach.call(elementos, function (el) {
      el.setAttribute('data-estado', estado);
      var etiqueta = el.querySelector('[data-estado-texto]');
      if (etiqueta) etiqueta.textContent = ESTADOS[estado];
    });
    if (estado !== 'publicado') return;

    var fila = document.querySelector('.platform[data-os="' + clave + '"]');
    if (!fila) return;
    Array.prototype.forEach.call(fila.querySelectorAll('[data-pendiente]'), function (el) { el.hidden = true; });

    var accion = fila.querySelector('[data-accion]');
    if (accion) {
      accion.textContent = '';
      lista.forEach(function (d, i) {
        var nombre = cadena(d.archivo) || 'el archivo';
        var rotulo = cadena(d.etiqueta) || ((i === 0 ? 'Descargar ' : '') + nombre);
        var enlace = texto('a', rotulo, i === 0 ? 'button' : 'text-link alt-download');
        enlace.title = nombre;
        enlace.href = d.url;
        accion.appendChild(enlace);
      });
    }

    var meta = fila.querySelector('[data-descarga]');
    if (meta) {
      meta.textContent = '';
      var v = cadena(info.version) || cadena(version);
      if (v) meta.appendChild(texto('p', 'Versión ' + v + '.'));
      lista.forEach(function (d) {
        var linea = cadena(d.archivo) || 'Archivo';
        if (cadena(d.tamano)) linea += ', ' + d.tamano;
        meta.appendChild(texto('p', linea + '. SHA-256:', 'download-file'));
        if (typeof d.sha256 === 'string' && SHA256.test(d.sha256)) {
          meta.appendChild(texto('code', d.sha256.toLowerCase()));
        } else {
          meta.appendChild(texto('p', 'Consulta el archivo SHA256SUMS de la release.'));
        }
      });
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
    if (sistema === 'otro') {
      if (nota) nota.textContent = 'MACE está disponible para Windows y Linux.';
      return;
    }
    var info = datos && datos.plataformas ? datos.plataformas[sistema] : null;
    if (cta && publicada(info)) {
      cta.textContent = 'Descargar para ' + NOMBRES[sistema];
      cta.href = descargasDe(info)[0].url;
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
        PLATAFORMAS.forEach(function (clave) { aplicarPlataforma(clave, datos.plataformas[clave], datos.version); });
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
