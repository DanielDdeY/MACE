# Web de descargas de MACE para Railway

Fecha: 2026-11-30, America/Lima.
Partida: rama `feat/web-railway`, creada desde `main` en 0dc6ceb (tras el #44).
Alcance pedido por el usuario: una página con el instalador de MACE para cada sistema operativo,
alojada en Railway. Solo se aloja la página; la aplicación no se ejecuta en la nube.

No hay cambios en la aplicación, la DLL, el helper, PawnIO, el protocolo, los pins, el instalador
ni las releases. `docs/index.html` (GitHub Pages) no se toca en este cambio.

## Resultado

Carpeta nueva `web/`, explicada en `web/README.md`:

- `site/`: la página (HTML, CSS, dos scripts, `releases.json`, logo y capturas).
- `Dockerfile` con `caddy:2.11-alpine` (la última versión publicada de Caddy es la v2.11.9, del
  2026-11-05).
- `Caddyfile`: escucha en `PORT`, CSP `default-src 'none'` con solo `'self'` para scripts, estilos,
  imágenes y `fetch`, HSTS, `nosniff`, sin cabecera `Server`, página 404 propia y caché de un día
  solo para imágenes.
- Sin `railway.json`. El primer borrador lo traía, pero la CLI de Railway avisa que «Config as
  Code» está obsoleto y deja de leerse el 2027-01-01. Por eso los ajustes (Dockerfile, comprobación
  de salud en `/`, reinicio `ON_FAILURE` y `PORT=8080`) se guardaron en el propio servicio y están
  listados en `web/README.md`.

## Despliegue

- Proyecto `MACE web`, entorno `production`, servicio `web`, en la cuenta de pago de ALI-SKAN.
- Dirección: https://web-production-97ad0842.up.railway.app
- Railway no lista los repositorios en los que el usuario solo es colaborador, aunque el dueño
  instale la app de Railway en GitHub (varios hilos del foro de Railway lo confirman). Por eso la
  web se sube con la CLI oficial (`railway up . --path-as-root`) desde la copia local.
- El primer intento falló porque el servicio tenía Root Directory `/web` y la CLI sube el contenido
  de `web/` como raíz: Railway buscó `/web`, no lo encontró y probó Railpack. Se dejó Root
  Directory vacío y Dockerfile Path `Dockerfile`, y el segundo despliegue terminó en `SUCCESS`.

## Diseño

Misma identidad que la interfaz MACE Neon (#47): cian eléctrico sobre azul noche, violeta para
gráficos y ámbar, verde y gris solo para estados. Se usan las fuentes que la app ya usa en Windows
(Franklin Gothic Medium, Segoe UI y Consolas), sin descargar ninguna.

- **Portada:** la captura real de Inicio dentro de un marco con esquinas cortadas, como la consola
  de la app. Al cargar, la consola se enciende una vez con una línea de barrido; es la única
  animación que no inicia el visitante.
- **Estado de las descargas** en la portada, con la forma de la ficha del equipo de la app: cada
  sistema con su piloto de color.
- **Tu sistema:** el navegador reconoce si el visitante usa Windows, Linux o macOS y marca esa fila.
  En un móvil, la portada explica que MACE es una aplicación de escritorio.
- **Descargas:** una fila por sistema, sin tarjetas repetidas. La del visitante se enciende con la
  barra cian que marca la opción activa del menú de la app.
- **Capturas:** seis pantallas en pestañas (Inicio, Alerta crítica, Procesador, Gráficos, Procesos
  e Historial), accesibles con teclado.
- **Instalación:** los cuatro pasos del instalador Inno actual (`installer/inno/mace.iss`):
  descarga, aviso de SmartScreen por falta de firma, casilla de PawnIO y primer arranque.
- **Tema claro y oscuro:** sigue al sistema y tiene el interruptor «Tema claro», como la app. La
  elección se guarda en `localStorage`. Cada captura existe en las dos versiones y solo se descarga
  la del tema activo.
- `prefers-reduced-motion` desactiva la animación de la portada, el fundido de las pestañas y el
  desplazamiento suave.
- Sin JavaScript, la página se lee completa: estados en el HTML y todas las capturas una debajo de
  otra.

## Estado de descargas sin consultar GitHub

La página de Daniel declaraba: «Esta página no incorpora fuentes externas ni consultas automáticas
de releases». Se mantiene así. El estado sale de `site/releases.json`, que se sirve desde el mismo
servidor. Para publicar un instalador se edita ese archivo (pasos en `web/README.md`).

Por seguridad, `app.js` solo crea el botón de descarga si la `url` empieza por
`https://github.com/DanielDdeY/MACE/releases/download/`. Además, escribe todo como texto
(`textContent`), nunca como HTML, y solo muestra un SHA-256 si tiene 64 caracteres hexadecimales.

Los artefactos de Actions no se enlazan (L09 de `docs/PENDIENTES_L.md`).

## Textos de Daniel conservados

Se mantienen literalmente: el aviso de revisión legal, las tres plataformas, la nota sobre v1.0.0,
v1.1.0-rc3 y v1.1.0, la sección *Code signing policy* (con ese título y el ancla `#firma`), la tabla
«Qué mide y de qué depende», «Requisitos y paquete», la privacidad de la aplicación y el pie.

Cambios que debe revisar Daniel:

1. En «PawnIO y Preview», «El instalador Inno definitivo y su encadenamiento siguen pendientes»
   pasa a «El instalador Inno lo ejecuta solo si aceptas la casilla, y sigue en pruebas». Desde el
   #43 el encadenamiento existe, pero sigue en pruebas.
2. En «Code signing policy» se quita «El despliegue de esta revisión documental queda pendiente de
   integración por el mantenedor», porque con esta web el despliegue es la integración en `main`.
3. Privacidad de «Esta página», adaptada al alojamiento: sin fuentes externas, cookies ni
   analítica; el sistema operativo se reconoce en el navegador; el tema se guarda solo en el
   navegador; Railway puede registrar datos técnicos de la conexión según su política. Se conserva
   «No se declara auditado el tratamiento del alojamiento como parte de MACE».

## Verificación

| Comprobación | Estado |
|---|---|
| La página carga desde un servidor local (`python -m http.server`) | VERIFICADO |
| Escritorio 1440 px, tema oscuro y claro (Edge sin interfaz) | VERIFICADO |
| Móvil 390 px: sin desplazamiento horizontal; la tabla se desplaza dentro de su marco | VERIFICADO |
| La animación de la portada termina y deja la consola visible; con movimiento reducido no se anima | VERIFICADO |
| Detección de Windows: la fila «Windows 10 y 11» queda marcada como «tu sistema» | VERIFICADO |
| `releases.json` con estado publicado y URL de release: botón «Descargar MACE-Setup.exe», SHA-256 y «Descargar para Windows» en la portada | VERIFICADO (copia de prueba fuera del repositorio) |
| `releases.json` con estado publicado y URL ajena: sin botón, la plataforma sigue «En pruebas» | VERIFICADO (copia de prueba) |
| Página 404 en los dos temas | VERIFICADO |
| Sin estilos ni scripts en línea, compatible con la CSP | VERIFICADO (búsqueda en los HTML) |
| El `Dockerfile` construye en Railway con `caddy:2.11-alpine` y Caddy arranca en el puerto 8080 | VERIFICADO (registros del despliegue `05720185`) |
| Comprobación de salud de Railway en `/` | VERIFICADO («healthcheck succeeded») |
| Cabeceras reales: CSP, HSTS, `nosniff`, `Referrer-Policy`, `Permissions-Policy`, COOP y CORP | VERIFICADO (`curl -I` a la dirección de Railway) |
| Ruta inexistente: código 404 con la página propia | VERIFICADO |
| `releases.json` como `application/json`, imágenes con caché de un día y HTML `no-cache` | VERIFICADO |
| La página publicada funciona con la CSP: scripts, imágenes, interruptor de tema y «tu sistema» | VERIFICADO (captura de Edge sobre la dirección de Railway) |
| Despliegue automático desde GitHub | NO VERIFICADO: Railway no muestra el repositorio a un colaborador |
| Navegadores distintos de Edge (Firefox, Safari) | NO VERIFICADO |
| Pestañas con teclado (flechas, Inicio y Fin) | NO VERIFICADO de forma interactiva; el código sigue el patrón ARIA de pestañas |

## Pendiente

1. Daniel revisa e integra el PR #48. Hasta entonces, lo publicado sale de la rama
   `feat/web-railway`.
2. Despliegue automático, opcional: Daniel como miembro del proyecto de Railway conecta el repo, o
   se prueba `railway service source connect` (detalles en `web/README.md`).
3. Decidir qué pasa con GitHub Pages (`docs/index.html`): redirigir a la dirección de Railway o
   desactivar Pages, para que haya una sola web.
4. Publicar el instalador solo cuando cierre la revisión legal, editando `releases.json`.
