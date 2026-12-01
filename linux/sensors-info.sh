#!/usr/bin/env bash
# Read-only diagnostic. Suggested chmod commands are printed, NEVER executed.
set -euo pipefail
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
source "$script_dir/demo-common.sh"
if [[ ${1:-} == --help ]]; then
    printf '%s\n' 'Uso: bash linux/sensors-info.sh' \
        'Solo lectura: /proc, hwmon, PCI y permisos RAPL. No carga NVML ni mide sensores.' \
        'Salida 0: archivos CPU/RAM/temperatura legibles; 2: falta un requisito obligatorio.' \
        'Las propuestas son texto; nunca ejecuta sudo, modprobe o chmod.'
    exit 0
fi
if (( $# )); then printf '%s\n' 'Opcion desconocida.' >&2; exit 2; fi
demo_require_linux_x64
if [[ $(id -u) == 0 ]]; then printf '%s\n' 'Ejecutar como usuario normal para comprobar sus permisos reales.' >&2; exit 2; fi
shopt -s nullglob
failed=0
for input in /proc/stat /proc/meminfo; do
    readable=0
    if [[ -r "$input" ]]; then readable=1; else failed=1; fi
    printf 'REQUIRED file=%s readable=%s\n' "$input" "$readable"
done
cpu_chips=0
cpu_inputs=0
for chip in /sys/class/hwmon/hwmon*; do
    [[ -r "$chip/name" ]] || continue
    name=$(< "$chip/name")
    printf 'HWMON name=%s\n' "$name"
    if [[ "$name" == coretemp || "$name" == k10temp ]]; then
        cpu_chips=$((cpu_chips + 1))
        for input in "$chip"/temp*_input; do
            readable=0
            if [[ -r "$input" ]]; then readable=1; cpu_inputs=$((cpu_inputs + 1)); fi
            printf 'CPU_TEMP file=%s readable=%s\n' "${input##*/}" "$readable"
            if (( ! readable )); then
                printf 'REVISION_MANUAL_NO_EJECUTADA: stat -c modo=%%a -- %q\n' "$input"
            fi
        done
    fi
done
if (( cpu_inputs == 0 )); then
    failed=1
    printf '%s\n' 'REQUIRED CPU_TEMPERATURE state=MISSING_OR_DENIED'
    if (( cpu_chips == 0 )); then
        if [[ -r /proc/cpuinfo ]] && grep -q '^vendor_id[[:space:]]*:[[:space:]]*GenuineIntel' /proc/cpuinfo; then
            printf '%s\n' 'PROPUESTA_NO_EJECUTADA (usuario decide cargar modulo): sudo modprobe coretemp'
        elif [[ -r /proc/cpuinfo ]] && grep -q '^vendor_id[[:space:]]*:[[:space:]]*AuthenticAMD' /proc/cpuinfo; then
            printf '%s\n' 'PROPUESTA_NO_EJECUTADA (usuario decide cargar modulo): sudo modprobe k10temp'
        else
            printf '%s\n' 'CPU_TEMP NO_VERIFICADO: no se propone un modulo sin identificar el proveedor.'
        fi
    else
        printf '%s\n' 'CPU_TEMP NO_VERIFICADO: revisar archivos/permisos; no se propone chmod general de hwmon.'
    fi
else
    printf 'REQUIRED CPU_TEMPERATURE readable_candidates=%s measured_values_verified=0\n' "$cpu_inputs"
fi
gpu_count=0
for gpu in /sys/bus/pci/devices/*; do
    [[ -r "$gpu/class" ]] || continue
    class=$(< "$gpu/class")
    [[ "$class" =~ ^0x[0-9a-fA-F]{6}$ ]] || continue
    if (( (16#${class#0x} >> 16) != 3 )); then continue; fi
    gpu_count=$((gpu_count + 1))
    vendor=unknown
    device=unknown
    if [[ -r "$gpu/vendor" ]]; then vendor=$(< "$gpu/vendor"); fi
    if [[ -r "$gpu/device" ]]; then device=$(< "$gpu/device"); fi
    case "$vendor" in
        0x8086) label=Intel ;;
        0x10de) label=NVIDIA ;;
        0x1002) label=AMD ;;
        *) label=Other ;;
    esac
    printf 'GPU pci=%s vendor=%s device=%s metrics_verified=0\n' "${gpu##*/}" "$label" "$device"
done
printf 'OPTIONAL GPU pci_devices=%s nvml_functions_probed=0\n' "$gpu_count"
printf '%s\n' 'Intel puede mostrar N/D; PCI presente no acredita temperatura ni otras metricas.'
declare -A seen=()
count=0
for package in /sys/class/powercap/intel-rapl* /sys/class/powercap/intel-rapl*/intel-rapl*; do
    [[ -r "$package/name" ]] || continue
    name=$(< "$package/name")
    [[ "$name" == package-* ]] || continue
    real=$(readlink -f -- "$package")
    [[ -z "${seen[$real]:-}" ]] || continue
    seen[$real]=1
    count=$((count + 1))
    energy="$package/energy_uj"
    mode=$(stat -c '%a' -- "$energy" 2>/dev/null || true)
    printf 'RAPL package=%s energy_readable=%s original_mode=%s\n' "$name" "$([[ -r "$energy" ]] && echo 1 || echo 0)" "${mode:-NO_VERIFICADO}"
    if [[ ! -r "$energy" && "$mode" =~ ^[0-7]{3,4}$ ]]; then
        printf 'PROPUESTA_NO_EJECUTADA: sudo chmod a+r -- %q\n' "$energy"
        printf 'RESTAURACION_MANUAL: sudo chmod %s -- %q\n' "$mode" "$energy"
    fi
done
printf 'RAPL packages_found=%s system_changes=0\n' "$count"
if (( count == 0 )); then
    printf '%s\n' 'OPTIONAL CPU_POWER state=NO_PROVIDER: sin zona package RAPL; dejar N/D, sin comando universal para habilitarla.'
fi
if (( failed )); then
    printf '%s\n' 'SENSORS NO_VERIFICADO required_files_missing_or_denied=1 measured_values_verified=0 system_changes=0'
    exit 2
fi
printf '%s\n' 'SENSORS PASS required_files_readable=1 measured_values_verified=0 nvml_functions_probed=0 system_changes=0'
