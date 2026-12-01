#!/usr/bin/env bash
# Read-only environment and sensor-file inventory. No NVML probe or installation.
set -euo pipefail
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
source "$script_dir/demo-common.sh"
jdk=''
while (( $# )); do
    case "$1" in
        --java-home)
            if (( $# < 2 )); then printf '%s\n' 'Falta carpeta para --java-home.' >&2; exit 2; fi
            jdk=$2; shift 2 ;;
        --help|-h)
            printf '%s\n' 'Uso: bash linux/preflight.sh [--java-home <JDK>]' \
                'Solo lectura: entorno y archivos de sensores. No compila ni carga NVML.' \
                'Salida 0 = requisitos detectados, 2 = falta un requisito; no acredita lecturas fisicas.'
            exit 0 ;;
        *) printf '%s\n' 'Opcion desconocida; usa --help.' >&2; exit 2 ;;
    esac
done
demo_require_linux_x64
printf 'PLATFORM Linux x86_64 kernel=%s\n' "$(uname -r)"
printf 'SESSION type=%s display_set=%s wayland_set=%s root=%s\n' \
    "${XDG_SESSION_TYPE:-unknown}" "$([[ -n "${DISPLAY:-}" ]] && echo 1 || echo 0)" \
    "$([[ -n "${WAYLAND_DISPLAY:-}" ]] && echo 1 || echo 0)" "$([[ $(id -u) == 0 ]] && echo 1 || echo 0)"
failed=0
if demo_select_jdk "$jdk"; then
    printf 'JAVA jdk_major=%s javac=1\n' "$DEMO_JAVA_MAJOR"
else
    failed=1
fi
if command -v mvn >/dev/null 2>&1; then
    printf '%s\n' 'MAVEN found=1'
else
    printf '%s\n' 'MAVEN found=0' 'ACCION MANUAL si falta Maven: sudo apt install maven'
    failed=1
fi
if [[ -z "${DISPLAY:-}" ]]; then
    printf '%s\n' 'FAIL DISPLAY: abrir desde una terminal de la sesion grafica (X11 en el equipo declarado).'
    failed=1
fi
if [[ $(id -u) == 0 ]]; then
    printf '%s\n' 'FAIL ROOT: ejecutar la demo como usuario normal, sin sudo.'
    failed=1
fi
libraries=''
if command -v ldconfig >/dev/null 2>&1; then
    libraries=$(ldconfig -p 2>/dev/null || true)
elif [[ -x /sbin/ldconfig ]]; then
    libraries=$(/sbin/ldconfig -p 2>/dev/null || true)
fi
if [[ -z "$libraries" ]]; then
    printf '%s\n' 'GTK3 NO_VERIFICADO: no se pudo consultar la cache de bibliotecas con ldconfig -p.'
    failed=1
else
    for library in libgtk-3.so.0 libgdk-3.so.0 libX11.so.6 libXtst.so.6 libXi.so.6 libXrender.so.1; do
        if [[ "$libraries" == *"$library"* ]]; then
            printf 'LIBRARY name=%s found=1\n' "$library"
        else
            printf 'LIBRARY name=%s found=0\n' "$library"
            failed=1
        fi
    done
    printf 'OPTIONAL nvml_found=%s opengl_found=%s\n' \
        "$([[ "$libraries" == *libnvidia-ml.so.1* ]] && echo 1 || echo 0)" \
        "$([[ "$libraries" == *libGL.so.1* ]] && echo 1 || echo 0)"
    if [[ "$libraries" != *libnvidia-ml.so.1* ]]; then
        printf '%s\n' 'NVML NO_VERIFICADO: revisar controlador ya instalado; no hay un comando universal de instalacion seguro.' \
            'CONSULTA_MANUAL_NO_EJECUTADA: ldconfig -p | grep -F libnvidia-ml.so.1'
    fi
fi
if ! bash "$script_dir/sensors-info.sh"; then failed=1; fi
if (( failed )); then
    printf '%s\n' 'PREFLIGHT NO_VERIFICADO: hay requisitos pendientes; no se instalo ni cambio nada.'
    exit 2
fi
printf '%s\n' 'PREFLIGHT PASS environment_and_sensor_files=1 gui_tested=0 measured_values_verified=0 nvml_functions_probed=0 system_changes=0'
