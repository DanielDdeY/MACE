package com.mace.infrastructure.system;

import com.mace.domain.model.DeviceIdentity;
import com.mace.domain.port.out.DeviceIdentityPort;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;

/**
 * Identidad del equipo leída del registro de Windows con FFM ({@code RegGetValueW} de
 * advapi32). Solo lectura de {@code HKEY_LOCAL_MACHINE}: no abre procesos hijos, no necesita
 * administrador y no depende de mace_native.dll. Lo que no se pueda leer queda vacío.
 */
public final class WindowsDeviceIdentityAdapter implements DeviceIdentityPort {

    static final String CPU_KEY = "HARDWARE\\DESCRIPTION\\System\\CentralProcessor\\0";
    static final String BIOS_KEY = "HARDWARE\\DESCRIPTION\\System\\BIOS";
    static final String WINDOWS_KEY = "SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion";

    /** HKEY_LOCAL_MACHINE es {@code (HKEY)(ULONG_PTR)(LONG)0x80000002}: el int se extiende con signo. */
    private static final long HKEY_LOCAL_MACHINE = (long) 0x80000002;
    private static final int RRF_RT_REG_SZ = 0x00000002;
    private static final int ERROR_SUCCESS = 0;
    private static final int MAX_VALUE_BYTES = 4096;

    /** Textos de relleno que algunos firmware dejan en lugar del fabricante o el modelo. */
    private static final Set<String> PLACEHOLDERS = Set.of("to be filled by o.e.m.", "system manufacturer",
            "system product name", "system version", "default string", "o.e.m.", "oem", "not applicable",
            "not specified", "none", "invalid", "unknown");
    private static final Map<String, String> BRANDS = Map.of("lenovo", "Lenovo", "hewlett-packard", "HP",
            "hp", "HP", "dell inc.", "Dell", "asustek computer inc.", "ASUS",
            "micro-star international co., ltd.", "MSI", "acer", "Acer",
            "gigabyte technology co., ltd.", "Gigabyte", "microsoft corporation", "Microsoft");

    /** Lectura de un valor REG_SZ de HKEY_LOCAL_MACHINE; sustituible en las pruebas. */
    @FunctionalInterface
    interface RegistryReader {
        Optional<String> read(String key, String value);
    }

    private final RegistryReader registry;
    private final String osName;

    public WindowsDeviceIdentityAdapter() {
        this(WindowsDeviceIdentityAdapter::readMachineString, System.getProperty("os.name", ""));
    }

    WindowsDeviceIdentityAdapter(RegistryReader registry, String osName) {
        this.registry = Objects.requireNonNull(registry, "registry no puede ser null");
        this.osName = osName == null ? "" : osName.strip();
    }

    @Override
    public DeviceIdentity read() {
        String manufacturer = brand(firstKnown(text(BIOS_KEY, "SystemManufacturer"),
                text(BIOS_KEY, "BaseBoardManufacturer")));
        String product = text(BIOS_KEY, "SystemProductName");
        String family = text(BIOS_KEY, "SystemFamily");
        // Lenovo guarda el tipo de máquina (p. ej. «82H8») como producto y el nombre comercial
        // como versión o familia; el resto de fabricantes usa el producto.
        // En un PC armado el firmware suele dejar el producto sin rellenar: entonces el modelo útil
        // es el de la placa base.
        String model = manufacturer.equals("Lenovo")
                ? firstKnown(text(BIOS_KEY, "SystemVersion"), family, product)
                : firstKnown(product, family, text(BIOS_KEY, "BaseBoardProduct"));
        String processor = text(CPU_KEY, "ProcessorNameString");
        return new DeviceIdentity(manufacturer, model, processor, operatingSystem());
    }

    private String operatingSystem() {
        String version = text(WINDOWS_KEY, "DisplayVersion");
        if (!osName.startsWith("Windows") || version.isEmpty()) return osName;
        return osName + ", versión " + version;
    }

    private String text(String key, String value) {
        String raw = registry.read(key, value).orElse("").strip().replaceAll("\\s+", " ");
        return PLACEHOLDERS.contains(raw.toLowerCase(Locale.ROOT)) ? "" : raw;
    }

    private static String brand(String manufacturer) {
        return BRANDS.getOrDefault(manufacturer.toLowerCase(Locale.ROOT), manufacturer);
    }

    private static String firstKnown(String... candidates) {
        return Stream.of(candidates).filter(candidate -> !candidate.isEmpty()).findFirst().orElse("");
    }

    static Optional<String> readMachineString(String key, String value) {
        try (Arena arena = Arena.ofConfined()) {
            var machine = MemorySegment.ofAddress(HKEY_LOCAL_MACHINE);
            var subKey = arena.allocateFrom(key, StandardCharsets.UTF_16LE);
            var name = arena.allocateFrom(value, StandardCharsets.UTF_16LE);
            var size = arena.allocate(JAVA_INT);
            int status = (int) Api.GET_VALUE.invokeExact(machine, subKey, name, RRF_RT_REG_SZ,
                    MemorySegment.NULL, MemorySegment.NULL, size);
            int bytes = size.get(JAVA_INT, 0);
            if (status != ERROR_SUCCESS || bytes < 2 || bytes > MAX_VALUE_BYTES) return Optional.empty();
            var data = arena.allocate(bytes, 2);
            status = (int) Api.GET_VALUE.invokeExact(machine, subKey, name, RRF_RT_REG_SZ,
                    MemorySegment.NULL, data, size);
            return status == ERROR_SUCCESS
                    ? Optional.of(data.getString(0, StandardCharsets.UTF_16LE)) : Optional.empty();
        } catch (Throwable error) {
            return Optional.empty(); // Sin identidad la vista sigue funcionando; nunca bloquea el arranque.
        }
    }

    private static final class Api {
        // advapi32 es una DLL del sistema (KnownDLLs), independiente del despliegue de MACE.
        static final MethodHandle GET_VALUE = Linker.nativeLinker().downcallHandle(
                SymbolLookup.libraryLookup("advapi32.dll", Arena.global()).find("RegGetValueW").orElseThrow(),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS, ADDRESS, JAVA_INT, ADDRESS, ADDRESS, ADDRESS));
    }
}
