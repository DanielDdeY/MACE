package com.mace.linux.demo;

import com.mace.domain.model.DeviceIdentity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Identidad del equipo en Linux para la ficha de Inicio, con las mismas reglas que la lectura del
 * registro en Windows: DMI de /sys/class/dmi/id (legible sin sudo), modelo de CPU de /proc/cpuinfo
 * y nombre de la distribución de /etc/os-release. Solo lectura; un dato que falta queda vacío y la
 * interfaz no lo inventa.
 */
final class LinuxDeviceIdentity {
    /** Textos de relleno que algunos firmware dejan en lugar del fabricante o el modelo. */
    private static final Set<String> PLACEHOLDERS = Set.of("to be filled by o.e.m.", "system manufacturer",
            "system product name", "system version", "default string", "o.e.m.", "oem", "not applicable",
            "not specified", "none", "invalid", "unknown");
    private static final Map<String, String> BRANDS = Map.of("lenovo", "Lenovo", "hewlett-packard", "HP",
            "hp", "HP", "dell inc.", "Dell", "asustek computer inc.", "ASUS",
            "micro-star international co., ltd.", "MSI", "acer", "Acer",
            "gigabyte technology co., ltd.", "Gigabyte", "microsoft corporation", "Microsoft");

    private LinuxDeviceIdentity() { }

    static DeviceIdentity read() {
        return read(Path.of("/sys/class/dmi/id"), Path.of("/proc/cpuinfo"), Path.of("/etc/os-release"));
    }

    static DeviceIdentity read(Path dmi, Path cpuinfo, Path osRelease) {
        String manufacturer = brand(firstKnown(field(dmi, "sys_vendor"), field(dmi, "board_vendor")));
        // Lenovo guarda el tipo de máquina como producto y el nombre comercial como versión; en un
        // PC armado el producto suele venir vacío y el modelo útil es el de la placa base.
        String model = manufacturer.equals("Lenovo")
                ? firstKnown(field(dmi, "product_version"), field(dmi, "product_family"), field(dmi, "product_name"))
                : firstKnown(field(dmi, "product_name"), field(dmi, "product_family"), field(dmi, "board_name"));
        return new DeviceIdentity(manufacturer, model, processor(cpuinfo), distribution(osRelease));
    }

    private static String field(Path dmi, String name) {
        String raw = firstLine(dmi.resolve(name));
        return PLACEHOLDERS.contains(raw.toLowerCase(Locale.ROOT)) ? "" : raw;
    }

    private static String processor(Path cpuinfo) {
        for (String line : lines(cpuinfo)) {
            int colon = line.indexOf(':');
            if (colon > 0 && line.substring(0, colon).strip().equals("model name")) {
                return clean(line.substring(colon + 1));
            }
        }
        return "";
    }

    private static String distribution(Path osRelease) {
        for (String line : lines(osRelease)) {
            if (line.startsWith("PRETTY_NAME=")) {
                return clean(line.substring("PRETTY_NAME=".length()).replaceAll("^[\"']|[\"']$", ""));
            }
        }
        return "Linux";
    }

    private static String firstLine(Path file) {
        List<String> lines = lines(file);
        return lines.isEmpty() ? "" : clean(lines.get(0));
    }

    private static List<String> lines(Path file) {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8);
        } catch (IOException | SecurityException | java.io.UncheckedIOException error) {
            return List.of(); // Sin permiso o sin archivo: el dato queda vacío, no se inventa.
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.strip().replaceAll("\\s+", " ");
    }

    private static String brand(String manufacturer) {
        return BRANDS.getOrDefault(manufacturer.toLowerCase(Locale.ROOT), manufacturer);
    }

    private static String firstKnown(String... candidates) {
        return Stream.of(candidates).filter(candidate -> !candidate.isEmpty()).findFirst().orElse("");
    }

    /** Comprobación con archivos de ejemplo; también imprime la identidad real de este equipo. */
    static void check() throws IOException {
        Path root = Files.createTempDirectory("mace-identity-");
        try {
            Path lenovo = fixture(root.resolve("lenovo"), Map.of("sys_vendor", "LENOVO", "product_name", "20XW0026US",
                    "product_version", "ThinkPad X1 Carbon Gen 9"));
            Path built = fixture(root.resolve("armado"), Map.of("sys_vendor", "To be filled by O.E.M.",
                    "product_name", "System Product Name", "board_vendor", "ASUSTeK COMPUTER INC.",
                    "board_name", "PRIME Z890-P WIFI"));
            Path empty = Files.createDirectories(root.resolve("vacio"));
            Path cpu = Files.writeString(root.resolve("cpuinfo"),
                    "processor\t: 0\nvendor_id\t: GenuineIntel\nmodel name\t: Intel(R) Core(TM)  i7-1185G7 @ 3.00GHz\n");
            Path os = Files.writeString(root.resolve("os-release"), "NAME=\"Linux Mint\"\nPRETTY_NAME=\"Linux Mint 22\"\n");

            expect(read(lenovo, cpu, os), "Lenovo ThinkPad X1 Carbon Gen 9", "Intel(R) Core(TM) i7-1185G7 @ 3.00GHz", "Linux Mint 22");
            expect(read(built, cpu, os), "ASUS PRIME Z890-P WIFI", "Intel(R) Core(TM) i7-1185G7 @ 3.00GHz", "Linux Mint 22");
            expect(read(empty, root.resolve("falta"), root.resolve("falta")), "", "", "Linux");
        } finally {
            try (Stream<Path> files = Files.walk(root)) {
                files.sorted((a, b) -> b.getNameCount() - a.getNameCount()).forEach(path -> path.toFile().delete());
            }
        }
        DeviceIdentity real = read();
        System.out.println("IDENTITY device=\"" + real.deviceName() + "\" cpu=\"" + real.processorName()
                + "\" os=\"" + real.operatingSystem() + "\"");
        System.out.println("PASS identity_cases=3 sudo=0");
    }

    private static Path fixture(Path dir, Map<String, String> values) throws IOException {
        Files.createDirectories(dir);
        for (var entry : values.entrySet()) Files.writeString(dir.resolve(entry.getKey()), entry.getValue() + "\n");
        return dir;
    }

    private static void expect(DeviceIdentity identity, String device, String cpu, String os) {
        if (!identity.deviceName().equals(device) || !identity.processorName().equals(cpu)
                || !identity.operatingSystem().equals(os)) {
            throw new IllegalStateException("Identidad inesperada: " + identity);
        }
    }
}
