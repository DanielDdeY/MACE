#!/usr/bin/env bash
set -euo pipefail
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
if [[ ${1:-} == --help || ${1:-} == -h ]]; then
    printf '%s\n' 'Uso: bash linux/build-native.sh' \
        'Compila C Linux y ejecuta CTest. Sin sudo, red, Maven ni cambios del sistema.'
    exit 0
fi
if (( $# )); then printf '%s\n' 'Opcion desconocida.' >&2; exit 2; fi
source "$script_dir/demo-common.sh"
demo_require_linux_x64
if [[ $(id -u) == 0 ]]; then printf '%s\n' 'No ejecutes la receta con sudo/root.' >&2; exit 2; fi
for tool in cmake cc ctest; do
    if ! command -v "$tool" >/dev/null 2>&1; then
        printf 'Falta requisito: %s. No se instalara automaticamente.\n' "$tool" >&2; exit 2
    fi
done
build_dir="$script_dir/target/native"
cmake -S "$script_dir/native" -B "$build_dir" -DCMAKE_BUILD_TYPE=Release \
    -DML_PORTABLE_TESTS_ONLY=OFF -DBUILD_TESTING=ON
cmake --build "$build_dir" --parallel 2
(cd "$build_dir" && ctest --output-on-failure)
printf '%s\n' 'PASS c_linux_build_and_ctest=1 java_ffi_tested=0 gui_tested=0'
