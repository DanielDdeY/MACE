package com.mace.presentation.view;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;

/**
 * ¿Quiere el usuario animaciones? Respeta «Efectos de animación» de Windows (Accesibilidad →
 * Efectos visuales), que Windows expone como {@code SPI_GETCLIENTAREAANIMATION}. Si no se puede
 * leer, se asume que sí, como Windows por defecto. {@code -Dmace.motion=off} las desactiva.
 */
public final class MotionPreference {

    private static final int SPI_GETCLIENTAREAANIMATION = 0x1042;
    private static final boolean ENABLED = read();

    private MotionPreference() {
    }

    public static boolean enabled() {
        return ENABLED;
    }

    private static boolean read() {
        if ("off".equalsIgnoreCase(System.getProperty("mace.motion", ""))) return false;
        if (!System.getProperty("os.name", "").startsWith("Windows")) return true;
        try (Arena arena = Arena.ofConfined()) {
            // user32 es una DLL del sistema; su búsqueda vive con el proceso, como en WindowsSingleInstance.
            MethodHandle systemParameters = Linker.nativeLinker().downcallHandle(
                    SymbolLookup.libraryLookup("user32.dll", Arena.global()).find("SystemParametersInfoW").orElseThrow(),
                    FunctionDescriptor.of(JAVA_INT, JAVA_INT, JAVA_INT, ADDRESS, JAVA_INT));
            var value = arena.allocate(JAVA_INT);
            int ok = (int) systemParameters.invokeExact(SPI_GETCLIENTAREAANIMATION, 0, value, 0);
            return ok == 0 || value.get(JAVA_INT, 0) != 0;
        } catch (Throwable error) {
            return true;
        }
    }
}
