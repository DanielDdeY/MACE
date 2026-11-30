# Web de MACE en Railway

Página estática de descargas de MACE: el estado del instalador para cada sistema operativo, las
capturas, los pasos de instalación y los textos de firma y privacidad. Railway solo sirve esta
página; la aplicación MACE no se ejecuta en la nube.

```
web/
├── Dockerfile      imagen de Caddy con la carpeta site/
├── Caddyfile       puerto de Railway, cabeceras de seguridad, caché y página 404
├── railway.json    configuración del servicio en Railway
└── site/           la página que se publica
    ├── index.html
    ├── 404.html
    ├── styles.css
    ├── theme.js    aplica el tema guardado antes de pintar
    ├── app.js      tema, pestañas de capturas, sistema del visitante y estado de descargas
    ├── releases.json
    └── img/        logo y capturas (datos simulados del modo Preview)
```

La página no usa fuentes externas, cookies, analítica ni la API de GitHub. Todo se sirve desde el
mismo servidor, y la política de seguridad de contenidos (CSP) del `Caddyfile` bloquea cualquier
otro origen.

## Conectar Railway (una sola vez)

El proyecto de Railway está en la cuenta de pago de ALI-SKAN, y el repositorio pertenece a
DanielDdeY. Railway necesita que su aplicación de GitHub tenga acceso a `DanielDdeY/MACE`, y solo
el dueño del repositorio puede concederlo.

1. ALI-SKAN crea el proyecto en Railway e invita a DanielDdeY desde **Project Settings → Members**.
2. Desde el proyecto, **New → GitHub Repo → DanielDdeY/MACE**. Si Railway no ve el repositorio,
   Daniel instala o autoriza la aplicación de Railway en GitHub para ese repositorio. Si lo pide
   ALI-SKAN, GitHub le envía la solicitud a Daniel para que la apruebe.
3. En el servicio creado, **Settings**:
   - **Source → Root Directory:** `/web`
   - **Source → Branch:** `main`
   - **Config-as-code → Railway Config File:** `/web/railway.json` (Railway no busca este archivo
     dentro del Root Directory; hay que darle la ruta completa).
4. **Settings → Networking → Generate Domain** para obtener la dirección `*.up.railway.app`.
   Si más adelante hay un dominio propio, se añade en el mismo sitio.
5. No hace falta ninguna variable: Railway pasa `PORT` y Caddy escucha en ese puerto.

Con `watchPatterns` en `/web/**`, Railway solo vuelve a desplegar cuando cambia algo dentro de
`web/`. Los cambios en la aplicación Java no generan despliegues de la web.

## Publicar un instalador

Mientras siga abierta la revisión legal no se publica ningún binario. Los artefactos de GitHub
Actions tampoco se enlazan, porque cuentan como distribución (`docs/PENDIENTES_L.md`, L09).

Cuando el instalador esté aprobado y subido a una release de GitHub:

1. En `site/releases.json`, para `windows`: `"estado": "publicado"` y rellenar `version`, `url`,
   `sha256` (64 caracteres hexadecimales) y `tamano` (por ejemplo, `"68 MiB"`).
2. `url` tiene que empezar por `https://github.com/DanielDdeY/MACE/releases/download/`. Con
   cualquier otra dirección, la página no muestra el botón y deja la plataforma «En pruebas».
3. Quitar de `index.html` el aviso de revisión legal pendiente si ya no aplica.
4. Commit en `main`: Railway despliega solo.

La página muestra entonces «Descargar MACE-Setup.exe» en Descargas, el SHA-256 para comprobarlo
y, a quien entra desde Windows, «Descargar para Windows» en la portada.

Los demás estados son `pruebas`, `planificado` y `no-previsto`. El texto de cada plataforma está en
`index.html` y se lee también sin JavaScript.

## Probar en local

Para ver la página sin cabeceras de seguridad:

```
python -m http.server 8080 --directory web/site
```

y abrir `http://localhost:8080`. Para probar la imagen completa, con Docker instalado:

```
docker build -t mace-web web
docker run --rm -e PORT=8080 -p 8080:8080 mace-web
```

## Capturas

Las imágenes de `site/img/capturas/` son la interfaz real de MACE con datos simulados (escenarios
`NORMAL` y `THERMAL_CRITICAL`) y la identidad «Equipo de demostración». No muestran ningún equipo
ni usuario reales. Hay una versión oscura y otra clara de cada captura; la página carga la del tema
activo.
