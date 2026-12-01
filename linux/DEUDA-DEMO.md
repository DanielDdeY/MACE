# Atajos y deuda de la demo Linux

01/12/2026. Usuario confirma apertura/cierre Preview del Paso 1.
Paso 2 implementado y comprobado con fixtures desde Windows;
**sensores físicos y UI real Mint NO VERIFICADOS**. Detalle en `PASO2-RESULTADOS.md`.

- Entrada, composición, Preview y POM Linux separados implementados; consolidar
  composición por plataforma después de la demo. Salidas/caché aisladas y
  clasificadores Linux explícitos; mantener coherencia con las fuentes compartidas.
- CPU/RAM/coretemp, NVML por FFM y RAPL opcional implementados. Carga/ABI NVML
  con driver 470 y sensores físicos pendientes; CP_* `.so` y paridad completa diferidas.
- IDs GPU Linux de sesión y fuente CPU diferenciados sin tocar ABI Windows;
  pulir etiquetas hwmon GPU. Reintentos/aislamiento/timeout de llamadas NVML pendientes.
- Ambos modos sin persistencia; real usa procesos/RSS de consulta, sin terminar
  procesos ni simular Private Bytes o respuesta X11. Revisar portabilidad de identidad.
- Instancia única Linux y detección de cuelgues de ventanas pendientes; la
  protección Win32 no es reutilizable como protección Linux.
- GPU/RAPL: N/D individual cuando no haya soporte o permisos; no inventar
  medidas. Acceso persistente, udev y revisión de permisos quedan para después.
- Preflight de entorno implementado; ampliar sensores en su paso correspondiente.
  Preview abrió/cerró según el usuario; hardware, UI/HUD/cierre del modo real pendientes.
  Suspensión, reinicio de contadores y límites de RAPL todavía no validados físicamente.
  Después: empaquetado, revisión de seguridad y licencias de distribución Linux.
