#!/usr/bin/env bash
set -euo pipefail
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd -P)
source "$script_dir/demo-common.sh"
jdk=''
scenario=DUAL_GPU
seed=42
software=0
offline=0
build_only=0
mode=--real
require_nvidia=false
usage() {
    printf '%s\n' \
        'Uso: bash linux/run-demo.sh [--real | --preview] [--java-home <JDK>] [--software]' \
        '     [--scenario DUAL_GPU|NORMAL|...] [--seed 42] [--offline]' \
        '     [--build-only | --check-real | --check-preview | --check-fixtures] [--require-nvidia]' \
        '     [--native-real | --check-native | --check-native-codec | --check-native-ffi]' \
        'C Linux explicito: ejecuta antes bash linux/build-native.sh; CPU/RAM, sensores pendientes de parte 3.' \
        'Paso 2: real por defecto; Preview siempre explicito. Sin root, DLL, helper o PawnIO.' \
        'Maven descarga solo desde Central; cache local linux/.m2, salida linux/target.'
}
while (( $# )); do
    case "$1" in
        --java-home|--scenario|--seed)
            if (( $# < 2 )); then printf '%s\n' 'Falta valor para una opcion.' >&2; exit 2; fi
            case "$1" in
                --java-home) jdk=$2 ;;
                --scenario) scenario=$2 ;;
                --seed) seed=$2 ;;
            esac
            shift 2 ;;
        --preview) mode=--preview; shift ;;
        --real) mode=--real; shift ;;
        --check-real) mode=--check-real; shift ;;
        --check-fixtures) mode=--check-fixtures; shift ;;
        --native-real) mode=--native-real; shift ;;
        --check-native) mode=--check-native; shift ;;
        --check-native-codec) mode=--check-native-codec; shift ;;
        --check-native-ffi) mode=--check-native-ffi; shift ;;
        --require-nvidia) require_nvidia=true; shift ;;
        --check-preview) mode=--check-preview; shift ;;
        --software) software=1; shift ;;
        --offline) offline=1; shift ;;
        --build-only) build_only=1; shift ;;
        --help|-h) usage; exit 0 ;;
        *) printf '%s\n' 'Opcion desconocida; usa --help.' >&2; exit 2 ;;
    esac
done
demo_require_linux_x64
if [[ $(id -u) == 0 ]]; then printf '%s\n' 'No ejecutes la demo con sudo/root.' >&2; exit 2; fi
demo_select_jdk "$jdk"
if ! command -v mvn >/dev/null 2>&1; then
    printf '%s\n' 'Falta Maven. Comando manual, si lo apruebas: sudo apt install maven' >&2
    exit 2
fi
if [[ ( "$mode" == --preview || "$mode" == --real || "$mode" == --native-real ) && $build_only == 0 ]]; then
    if [[ -z "${DISPLAY:-}" ]]; then printf '%s\n' 'Falta DISPLAY; abre una terminal de la sesion grafica.' >&2; exit 2; fi
fi
if [[ ( "$mode" == --native-real || "$mode" == --check-native ) && $build_only == 0 ]]; then
    if [[ ! -f "$script_dir/target/native/libmace_linux.so" ]]; then
        printf '%s\n' 'Falta libmace_linux.so: ejecuta bash linux/build-native.sh. No se usara el backend Java como fallback.' >&2
        exit 2
    fi
fi
if [[ "$mode" == --check-native-ffi && $build_only == 0 && ! -f "$script_dir/target/native/tests/libml_abi_fixture.so" ]]; then
    printf '%s\n' 'Falta la biblioteca simulada FFM: ejecuta bash linux/build-native.sh.' >&2; exit 2
fi
# Environment changes exist only inside this script and its child processes.
export JAVA_HOME="$DEMO_JAVA_HOME"
export PATH="$JAVA_HOME/bin:$PATH"
maven=(mvn -B -ntp -s "$script_dir/maven-settings.xml" -gs "$script_dir/maven-settings.xml"
    -f "$script_dir/pom.xml" -Plinux "-Dmaven.repo.local=$script_dir/.m2/repository")
if (( offline )); then maven+=(-o); fi
"${maven[@]}" "-Dmdep.outputFile=$script_dir/target/runtime-classpath.txt" compile dependency:build-classpath
if (( build_only )); then printf '%s\n' 'BUILD PASS gui_tested=0 sensors_tested=0'; exit 0; fi
classpath="$script_dir/target/classes:$(< "$script_dir/target/runtime-classpath.txt")"
options=(--enable-native-access=ALL-UNNAMED "-Dmace.mock.scenario=$scenario" "-Dmace.mock.seed=$seed"
    "-Dmace.linux.requireNvidia=$require_nvidia" "-Dmace.linux.check.output=$script_dir/target")
if [[ "$mode" == --native-real || "$mode" == --check-native ]]; then
    options+=("-Dmace.linux.native.lib=$script_dir/target/native/libmace_linux.so")
fi
if [[ "$mode" == --check-native-ffi ]]; then
    options+=("-Dmace.linux.native.fixture=$script_dir/target/native/tests/libml_abi_fixture.so")
fi
if (( software )); then options+=(-Dprism.order=sw); fi
simulated=0
if [[ "$mode" == --preview || "$mode" == --check-preview || "$mode" == --check-fixtures ]]; then simulated=1; fi
printf 'START mode=%s simulated=%s software_rendering=%s\n' "${mode#--}" "$simulated" "$software"
exec "$DEMO_JAVA" "${options[@]}" -cp "$classpath" com.mace.linux.demo.LinuxDemoLauncher "$mode"
