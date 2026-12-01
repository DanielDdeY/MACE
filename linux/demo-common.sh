#!/usr/bin/env bash
# Shared helpers; no installation, permission changes or system configuration.

demo_select_jdk() {
    local requested=${1:-} metadata major
    if [[ -n "$requested" ]]; then
        DEMO_JAVA="$requested/bin/java"
    elif [[ -n "${JAVA_HOME:-}" ]]; then
        DEMO_JAVA="$JAVA_HOME/bin/java"
    else
        DEMO_JAVA=$(command -v java || true)
    fi
    if [[ -z "$DEMO_JAVA" || ! -x "$DEMO_JAVA" ]]; then
        printf '%s\n' 'FAIL JAVA: falta JDK 22+. Indica --java-home <carpeta-JDK>.' >&2
        return 2
    fi
    if ! metadata=$("$DEMO_JAVA" -XshowSettings:properties -version 2>&1); then
        printf '%s\n' 'FAIL JAVA: no se pudo ejecutar el JDK seleccionado.' >&2
        return 2
    fi
    major=$(awk -F ' = ' '/java.specification.version = / { print $2; exit }' <<< "$metadata")
    if [[ ! "$major" =~ ^[0-9]+$ ]] || (( major < 22 )); then
        printf '%s\n' 'FAIL JAVA: se necesita JDK 22 o posterior (FFM final).' >&2
        return 2
    fi
    DEMO_JAVA_MAJOR=$major
    DEMO_JAVA_HOME=$(awk -F ' = ' '/java.home = / { print $2; exit }' <<< "$metadata")
    if [[ -z "$DEMO_JAVA_HOME" || ! -x "$DEMO_JAVA_HOME/bin/javac" ]]; then
        printf '%s\n' 'FAIL JAVA: se necesita un JDK completo con javac, no solo un JRE.' >&2
        return 2
    fi
    DEMO_JAVA="$DEMO_JAVA_HOME/bin/java"
}

demo_require_linux_x64() {
    if [[ $(uname -s) != Linux || $(uname -m) != x86_64 ]]; then
        printf '%s\n' 'FAIL PLATFORM: esta receta JavaFX es para Linux x86_64.' >&2
        return 2
    fi
}
