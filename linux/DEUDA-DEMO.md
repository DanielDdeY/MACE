# Deuda Linux tras la parte 3 C/Java

2026-12-01. Estado actual de implementación; no sustituye las pruebas físicas.

## Implementado

- Backend único C para CPU/RAM, hwmon, RAPL y NVML; puente FFM Java con estados
  por métrica, validación de identidad PCI y antigüedad nativa de 3 s.
- Retirada autorizada de siete clases del backend Java de hardware y su prueba
  de fixtures. El classpath nuevo excluye el bytecode antiguo.
- Preview explícito y simulado; sin fallback automático ante errores del modo real.
- Windows, sus proveedores/ABI y la imagen quedan fuera de estos cambios.

## Evidencia y pendientes

- VERIFICADO POR EL USUARIO en parte 2: tests con código 0 y uso CPU/RAM en UI.
  No extrapolar al código nuevo de hwmon/RAPL/NVML de parte 3.
- Parte 3: pruebas portables y FFM simuladas en host Windows; ejecución física
  Linux, temperaturas/VRAM C y cierre nuevo siguen NO VERIFICADOS por el agente.
- Suspensión/reanudación y caducidad inmediata físicas pendientes. CLOCK_BOOTTIME
  y fixtures no prueban el comportamiento real del equipo suspendido.
- Llamadas NVML sin timeout/aislamiento de proceso: pueden detener al trabajador;
  Poll no espera y los valores válidos caducan. Cierre BUSY conserva recursos.
- RAPL: permisos físicos, múltiples paquetes y wrap real pendientes. No cambiar
  permisos ni elevar como parte de la prueba. No reconstruir wraps múltiples.
- Procesos/RSS siguen en Java y solo consulta; sin Private Bytes, terminación
  ni detección de respuesta X11. Su migración no forma parte de este plan.
- Instancia única Linux, persistencia, empaquetado y firma quedan pendientes.
- No se promete soporte de GPU Intel/NVIDIA distinto del verificado por equipo.
- Límites y receta manual: [native/README.md](native/README.md).
- Distribución futura: excluir fixtures, diagnósticos, scripts, caché y logs;
  revisar licencias/seguridad del payload real antes de publicar un instalador.

Los informes PASO1/2/3 y PARTE1/2 son históricos. La demo Java fue guardada por
el usuario fuera de esta vía activa; no se asume su rama o ubicación exacta.
