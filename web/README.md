# Web de MACE en Railway

Página estática de descargas de MACE: el estado del instalador para cada sistema operativo, las
capturas, los pasos de instalación y los textos de firma y privacidad. Railway solo sirve esta
página; la aplicación MACE no se ejecuta en la nube.

Dirección actual: https://web-production-97ad0842.up.railway.app

```
web/
├── Dockerfile      imagen de Caddy con la carpeta site/
├── Caddyfile       puerto de Railway, cabeceras de seguridad, caché y página 404
└── site/           la página que se publica
    ├── index.html
    ├── 404.html
    ├── styles.css
    ├── theme.js    aplica el tema guardado antes de pintar
    ├── app.js      tema, pestañas de capturas, sistema del visitante y estado de descargas
    ├── releases.json
    └── img/        logo y capturas (datos simulados del modo de desarrollo)
```

La página no usa fuentes externas, cookies, analítica ni la API de GitHub. Todo se sirve desde el
mismo servidor, y la política de seguridad de contenidos (CSP) del `Caddyfile` bloquea cualquier
otro origen.

## Servicio en Railway

Proyecto `MACE web`, entorno `production`, servicio `web`, en la cuenta de ALI-SKAN.

| Ajuste del servicio | Valor |
|---|---|
| Root Directory | vacío (se sube solo la carpeta `web/`) |
| Dockerfile Path | `Dockerfile` |
| Healthcheck Path | `/` (60 s) |
| Restart Policy | `ON_FAILURE`, 5 reintentos |
| Variable `PORT` | `8080` |
| Dominio | `web-production-97ad0842.up.railway.app`, puerto 8080 |

Estos ajustes están guardados en el propio servicio. No se usa `railway.json` porque Railway lo
marcó como obsoleto («Config as Code») y deja de leerlo el 2027-01-01.

## Publicar cambios de la web

El repositorio es de DanielDdeY y Railway no deja conectar repos en los que solo eres colaborador,
así que la web se sube con la CLI oficial de Railway desde una copia local del repositorio.

Una sola vez, en PowerShell:

```powershell
npm i -g @railway/cli
railway login
cd <ruta del repo>\MACE\web
railway link        # workspace, proyecto "MACE web", entorno production, servicio web
```

Cada vez que cambie algo en `web/`, con la rama que tenga esos cambios:

```powershell
cd <ruta del repo>\MACE\web
railway up . --path-as-root --ci -m "descripcion del cambio"
```

`--path-as-root` sube el contenido de `web/` como raíz, que es donde están el `Dockerfile` y el
`Caddyfile`. Sin él, Railway busca una carpeta `/web` dentro de lo subido y falla.

Para comprobar el resultado:

```powershell
railway deployment list
railway logs --lines 30
```

### Despliegue automático (opcional, más adelante)

Si se quiere que cada cambio en `main` se publique solo, hay dos caminos:

- Que DanielDdeY sea miembro del proyecto de Railway y conecte el repositorio desde su cuenta
  (Settings → Source → Connect Repo).
- O probar con la CLI: `railway service source connect --repo DanielDdeY/MACE --branch main --service web`.

En los dos casos hay que cambiar **Root Directory** a `/web` y, en **Watch Paths**, poner `/web/**`
para que los cambios de la aplicación Java no vuelvan a desplegar la web.

## Publicar un instalador

Mientras siga abierta la revisión legal no se publica ningún binario. Los artefactos de GitHub
Actions tampoco se enlazan, porque cuentan como distribución (`docs/PENDIENTES_L.md`, L09).

Cuando el instalador esté aprobado y subido a una release de GitHub:

1. En `site/releases.json`, para `windows`: `"estado": "publicado"` y rellenar `version`, `url`,
   `sha256` (64 caracteres hexadecimales) y `tamano` (por ejemplo, `"68 MiB"`).
2. `url` tiene que empezar por `https://github.com/DanielDdeY/MACE/releases/download/`. Con
   cualquier otra dirección, la página no muestra el botón y deja la plataforma «En pruebas».
3. Quitar de `index.html` el aviso de revisión legal pendiente si ya no aplica.
4. Subir el cambio con `railway up` (ver arriba).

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
