#!/usr/bin/env bash
set -euo pipefail
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
jdk=''
require_nvidia=false
require_cpu_temperature=false
while (( $# )); do
    case "$1" in
        --java-home)
            if (( $# < 2 )); then printf '%s\n' 'Falta ruta del JDK.' >&2; exit 2; fi
            jdk=$2; shift 2 ;;
        --help|-h)
            printf '%s\n' 'Uso: bash linux/test-native.sh [--java-home <JDK>] [--require-cpu-temperature] [--require-nvidia]' \
                'C/CTest, Java offline, codec, fixture FFM y sensores reales C; sin ventana ni sudo.'
            exit 0 ;;
        --require-nvidia) require_nvidia=true; shift ;;
        --require-cpu-temperature) require_cpu_temperature=true; shift ;;
        *) printf '%s\n' 'Opcion desconocida.' >&2; exit 2 ;;
    esac
done
source "$script_dir/demo-common.sh"
demo_require_linux_x64
demo_select_jdk "$jdk"
bash "$script_dir/build-native.sh"
# Reuse the established Maven recipe and its isolated cache. No new downloads.
bash "$script_dir/run-demo.sh" --java-home "$DEMO_JAVA_HOME" --build-only --offline
classpath="$script_dir/target/native-classes:$(< "$script_dir/target/runtime-classpath.txt")"
java_options=(--enable-native-access=ALL-UNNAMED)
"$DEMO_JAVA" "${java_options[@]}" -cp "$classpath" com.mace.linux.demo.NativeCpuRamChecks --codec
"$DEMO_JAVA" "${java_options[@]}" -cp "$classpath" com.mace.linux.demo.NativeCpuRamChecks \
    --fixture "$script_dir/target/native/tests/libml_abi_fixture.so"
"$DEMO_JAVA" "${java_options[@]}" "-Dmace.linux.native.lib=$script_dir/target/native/libmace_linux.so" \
    "-Dmace.linux.requireNvidia=$require_nvidia" "-Dmace.linux.requireCpuTemperature=$require_cpu_temperature" \
    -cp "$classpath" com.mace.linux.demo.LinuxDemoLauncher --check-native
printf '%s\n' 'PASS native_part3_checks=1 simulated_and_real_separate=1 gui_tested=0'
