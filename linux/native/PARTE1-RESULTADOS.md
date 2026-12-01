# Parte 1 — diseño de la separación C/Java Linux

Fecha: 2026-12-01. Rama: LHM_implementado.
Commit de partida: 4f4202fd767474d8b016107ff4b6d5050715627b.
Árbol de trabajo inicial: limpio. No se creó commit.

## Realizado

- Revisión de LinuxCpuMemory, LinuxSensorsAdapter, NvmlLibrary, RealSession,
  launcher y composición Linux; modelos de estado/proveedor y CMake/API Windows.
- CONTRATO.md fija biblioteca separada, API de caché, tipos, tamaños objetivo,
  mapeo de estados, PCI, unidades, antigüedad, cierre y criterios de aceptación.
- Se separa la identificación GPU Linux del LUID de sesión Windows. No se
  reutilizan los códigos de proveedores Windows como si fueran Linux.
- Se identifican los archivos Linux existentes que podrían causar conflictos
  de merge en las partes siguientes; esta entrega solo añade documentación.

## VERIFICADO por lectura

La demo actual obtiene CPU/RAM desde Java; NVIDIA usa FFM directamente sobre
NVML. El CMake nativo actual exige Windows/MSVC y no construye una .so Linux.
Los modelos compartidos permiten métricas no válidas sin presentarlas como cero.
El cierre actual se ejecuta fuera del hilo JavaFX.

La comprobación de esta entrega consiste en revisar el diff y las rutas
afectadas. No corresponde ejecutar regresión de producto por documentos nuevos.

## NO VERIFICADO / pendiente

- Tamaños y offsets del nuevo contrato mediante compilación C/FFM.
- Compilación Linux, parsers nativos, hilo/caché y cierre: no implementados aún.
- Correspondencia física Java/C, sensores, RAPL y NVML desde C.
- Caducidad real tras suspensión, bloqueo de driver y estabilidad de la UI.
- Compatibilidad con otras arquitecturas y versión mínima de glibc.

La enumeración inicial de distribuciones WSL recibió acceso denegado en el
sandbox. La consulta posterior, autorizada fuera del sandbox, solo enumeró
docker-desktop. No se inició ni utilizó esa distribución, ni se instaló o
reconfiguró WSL. No hay compilación Linux acreditada por esa consulta.

## Secuencia

1. Parte 1: contrato documentado, esta entrega.
2. Parte 2: implementar CPU/RAM y puente FFM con activación explícita y pruebas.
3. Parte 3: trasladar hwmon/RAPL/NVML y verificar físicamente con comandos manuales.

La presentación sigue usando exactamente el comando existente. Esta entrega
no modifica código, cachés, imagen, instalador, permisos ni dependencias.
