# Atajos y deuda de la demo Linux

01/12/2026. Paso 1 implementado en fuentes y compilado desde Windows;
**validación Mint pendiente**. Detalle en `PASO1-RESULTADOS.md`.

- Entrada, composición, Preview y POM Linux separados implementados; consolidar
  composición por plataforma después de la demo. Salidas/caché aisladas y
  clasificadores Linux explícitos; mantener coherencia con las fuentes compartidas.
- CPU/RAM mediante `/proc` y hwmon, NVML por FFM aprobado y pendiente; biblioteca
  CP_* `.so` y paridad completa del contrato se difieren.
- Resolver etiquetas de proveedor e identidad GPU Linux sin cambiar IDs ni
  reutilizar proveedores reservados de la ABI Windows.
- Preview ya usa caja negra sin persistencia y solo procesos simulados. El modo
  real pendiente necesita procesos de consulta o N/D explícito y sin terminación real.
- Instancia única Linux y detección de cuelgues de ventanas pendientes; la
  protección Win32 no es reutilizable como protección Linux.
- GPU/RAPL: N/D individual cuando no haya soporte o permisos; no inventar
  medidas. Acceso persistente, udev y revisión de permisos quedan para después.
- Preflight de entorno implementado; ampliar sensores en su paso correspondiente.
  Todas las pruebas físicas Mint, incluido Preview, HUD y cierre, pendientes.
  Después: empaquetado, revisión de seguridad y licencias de distribución Linux.
