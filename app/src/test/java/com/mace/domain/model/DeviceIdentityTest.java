package com.mace.domain.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeviceIdentityTest {

    @Test
    void elNombreNoRepiteElFabricante() {
        assertEquals("HP Laptop 14s", new DeviceIdentity("HP", "HP Laptop 14s", "", "").deviceName());
        assertEquals("Lenovo IdeaPad 3", new DeviceIdentity("Lenovo", "IdeaPad 3", "", "").deviceName());
        assertEquals("Dell", new DeviceIdentity("Dell", "", "", "").deviceName());
        assertEquals("", DeviceIdentity.unknown().deviceName());
    }

    @Test
    void normalizaEspaciosYNulos() {
        DeviceIdentity identity = new DeviceIdentity(null, "  Equipo   simulado ", "Intel   Core", null);
        assertEquals("", identity.manufacturer());
        assertEquals("Equipo simulado", identity.model());
        assertEquals("Intel Core", identity.processorName());
        assertEquals("", identity.operatingSystem());
    }
}
