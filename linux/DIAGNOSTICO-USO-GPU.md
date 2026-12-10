# Diagnóstico de uso NVIDIA — 2026-12-01

El usuario observa temperatura y VRAM en su NVIDIA, pero utilization y fan devuelven N/A.
La consulta NV-CONTROL a `[gpu:0]/GPUUtilization` no encuentra el destino.
`xrandr --listproviders` enumera modesetting y NVIDIA-G0. Esto es compatible con
render offload; los bits de capacidades no son porcentajes de uso.
Se mantiene el ventilador de GPU en N/D: no se atribuye el ventilador ASUS a la GPU.

## Comprobación manual, sin sudo

Desde la raíz del repositorio en Linux, con Python 3 disponible:

```bash
python3 linux/diagnostico-uso-nvidia.py --pci 0000:04:00.0
echo "EXIT=$?"
```

Solo carga la NVML instalada y consulta la NVIDIA por PCI, cinco veces.
No instala, descarga, escribe archivos ni modifica controladores, Xorg o PRIME.
No consulta nombres de usuario, UUID ni números de serie. No sustituye el backend Java.

- `DIRECT rc=0` y porcentaje en rango: la consulta habitual devuelve uso.
- `samples_advanced=1`: otra API devuelve muestras cuyo timestamp avanza durante la prueba.
- Código 0: se observó alguna de esas condiciones; no demuestra precisión bajo carga ni integración en MACE.
- Código 2: no se acreditó una fuente de uso; leer los códigos anteriores. No significa uso cero.
- `NOT_SUPPORTED`: la consulta no está soportada; `NOT_FOUND` puede significar ausencia de muestras.
- Un valor cero devuelto correctamente es admisible; un error no se convierte en cero.
- Un timestamp sin avanzar no se considera evidencia suficiente de una muestra nueva.

La documentación actual ofrece `nvmlDeviceGetSamples` para dispositivos Kepler o posteriores
plenamente soportados, pero permite NOT_SUPPORTED por dispositivo. Su disponibilidad y utilidad
con la 920M/driver 470 son **NO VERIFICADO** hasta ejecutar esta prueba en el equipo.
Si funciona, aún debe diseñarse la validación de antigüedad antes de integrarlo en Java.
No se recomienda cambiar driver ni configuración gráfica para intentar forzar la lectura.

## Fuentes oficiales consultadas el 2026-12-01

- [Consultas NVML: GetSamples y GetUtilizationRates](https://docs.nvidia.com/deploy/nvml-api/latest/api/group__nvmlDeviceQueries.html).
- [Enums de muestras y tipos](https://docs.nvidia.com/deploy/nvml-api/latest/api/group__nvmlDeviceStructs.html).
- [nvmlSample_t](https://docs.nvidia.com/deploy/nvml-api/latest/api/structnvmlSample__t.html) y [nvmlValue_t](https://docs.nvidia.com/deploy/nvml-api/latest/api/unionnvmlValue__t.html).

## Verificación del diagnóstico

**VERIFICADO** en Windows: sintaxis Python, estructura Sample de 16 bytes con valor en
offset 8, seis casos simulados (símbolo ausente, NOT_SUPPORTED, cero legítimo,
porcentaje fuera de rango, tipo incorrecto y tamaño excesivo), y rechazo de ejecución
fuera de Linux con código 2. Ninguna prueba cargó NVML ni ejecutó MACE.

Prueba física, variación bajo carga y lectura en la UI: **NO VERIFICADO** por el agente.
