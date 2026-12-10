package com.mace.domain.model;

import java.util.Locale;

/**
 * Identidad del equipo para mostrarla al usuario: fabricante, modelo, nombre comercial del
 * procesador y sistema operativo. Un campo vacío significa «desconocido»; nunca se inventa un
 * valor para rellenarlo.
 *
 * @param manufacturer    fabricante del equipo (p. ej. «HP», «Lenovo»)
 * @param model           modelo comercial (p. ej. «HP Laptop 14s-fq0xxx», «IdeaPad 3 15ITL6»)
 * @param processorName   nombre comercial del procesador (p. ej. «AMD Ryzen 3 4300U with Radeon Graphics»)
 * @param operatingSystem sistema operativo (p. ej. «Windows 11, versión 25H2»)
 */
public record DeviceIdentity(String manufacturer, String model, String processorName, String operatingSystem) {

    public DeviceIdentity {
        manufacturer = normalize(manufacturer);
        model = normalize(model);
        processorName = normalize(processorName);
        operatingSystem = normalize(operatingSystem);
    }

    /** Equipo sin datos de identidad (fuera de Windows o si el registro no responde). */
    public static DeviceIdentity unknown() {
        return new DeviceIdentity("", "", "", "");
    }

    /**
     * Nombre del equipo para un título: el modelo, precedido del fabricante si el modelo no lo
     * incluye ya («HP» + «HP Laptop 14s» da «HP Laptop 14s»). Vacío si no se conoce ninguno.
     */
    public String deviceName() {
        if (model.isEmpty()) return manufacturer;
        if (manufacturer.isEmpty()
                || model.toLowerCase(Locale.ROOT).startsWith(manufacturer.toLowerCase(Locale.ROOT))) {
            return model;
        }
        return manufacturer + " " + model;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().replaceAll("\\s+", " ");
    }
}
