#!/usr/bin/env bash
# Read-only diagnostic. Suggested chmod commands are printed, NEVER executed.
set -euo pipefail
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
source "$script_dir/demo-common.sh"
if [[ ${1:-} == --help ]]; then
    printf '%s\n' 'Uso: bash linux/sensors-info.sh' 'Solo lectura: nombres hwmon y permisos RAPL; muestra propuestas sin ejecutarlas.'
    exit 0
fi
if (( $# )); then printf '%s\n' 'Opcion desconocida.' >&2; exit 2; fi
demo_require_linux_x64
if [[ $(id -u) == 0 ]]; then printf '%s\n' 'Ejecutar como usuario normal para comprobar sus permisos reales.' >&2; exit 2; fi
shopt -s nullglob
for chip in /sys/class/hwmon/hwmon*; do
    [[ -r "$chip/name" ]] || continue
    name=$(< "$chip/name")
    printf 'HWMON name=%s\n' "$name"
    if [[ "$name" == coretemp || "$name" == k10temp ]]; then
        for input in "$chip"/temp*_input; do
            printf 'CPU_TEMP file=%s readable=%s\n' "${input##*/}" "$([[ -r "$input" ]] && echo 1 || echo 0)"
        done
    fi
done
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
