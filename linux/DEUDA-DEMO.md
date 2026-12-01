# Atajos y deuda de la demo Linux

01/12/2026. **VERIFICADO POR EL USUARIO:** apertura/cierre Preview y primera
prueba satisfactoria del Paso 2, con datos CPU/NVIDIA e Intel integrada N/D.
No se asumen valores, JDK, RAPL por campo, renderizador o duración no indicados.
**PENDIENTE:** preflight ampliado, humo de 120 s y cierre real del Paso 3.

- Entrada, composición, Preview y POM Linux separados implementados; consolidar
  composición por plataforma después de la demo. Salidas/caché aisladas y
  clasificadores Linux explícitos; mantener coherencia con las fuentes compartidas.
- CPU/RAM/coretemp, NVML por FFM y RAPL opcional implementados; primera prueba
  general CPU/NVIDIA aceptada por el usuario. RAPL y casos físicos adicionales
  sin detalle siguen pendientes; CP_* `.so` y paridad completa diferidas.
- IDs GPU Linux de sesión y fuente CPU diferenciados sin tocar ABI Windows;
  pulir etiquetas hwmon GPU. Reintentos/aislamiento/timeout de llamadas NVML pendientes.
- Ambos modos sin persistencia; real usa procesos/RSS de consulta, sin terminar
  procesos ni simular Private Bytes o respuesta X11. Revisar portabilidad de identidad.
- Instancia única Linux y detección de cuelgues de ventanas pendientes; la
  protección Win32 no es reutilizable como protección Linux.
- GPU/RAPL: N/D individual cuando no haya soporte o permisos; no inventar
  medidas. Acceso persistente, udev y revisión de permisos quedan para después.
- Preflight de entorno y archivos ampliado; ejecución nueva en Mint, HUD y
  humo/cierre real pendientes. Guion y checklist preparados en `GUIA-DEMO.md`.
- Suspensión, reinicio de contadores y límites de RAPL sin validación física.
  Después: empaquetado, revisión de seguridad y licencias de distribución Linux.
- Caché Maven todavía versionada en LHM_implementado (834 archivos al inicio
  de este paso); retirarla del seguimiento es una limpieza separada pendiente.
