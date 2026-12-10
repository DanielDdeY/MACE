package com.mace.infrastructure.system;

import com.mace.domain.model.DeviceIdentity;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static com.mace.infrastructure.system.WindowsDeviceIdentityAdapter.BIOS_KEY;
import static com.mace.infrastructure.system.WindowsDeviceIdentityAdapter.CPU_KEY;
import static com.mace.infrastructure.system.WindowsDeviceIdentityAdapter.WINDOWS_KEY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class WindowsDeviceIdentityAdapterTest {

    @Test
    void portatilHpUsaElProductoYLimpiaElNombreDelProcesador() {
        DeviceIdentity identity = read(Map.of(
                BIOS_KEY + "|SystemManufacturer", "HP",
                BIOS_KEY + "|SystemProductName", "HP Laptop 14s-fq0xxx",
                CPU_KEY + "|ProcessorNameString", "AMD Ryzen 3 4300U with Radeon Graphics         ",
                WINDOWS_KEY + "|DisplayVersion", "25H2"), "Windows 11");
        assertEquals("HP Laptop 14s-fq0xxx", identity.deviceName());
        assertEquals("AMD Ryzen 3 4300U with Radeon Graphics", identity.processorName());
        assertEquals("Windows 11, versión 25H2", identity.operatingSystem());
    }

    @Test
    void lenovoUsaElNombreComercialEnLugarDelTipoDeMaquina() {
        DeviceIdentity identity = read(Map.of(
                BIOS_KEY + "|SystemManufacturer", "LENOVO",
                BIOS_KEY + "|SystemProductName", "82H8",
                BIOS_KEY + "|SystemVersion", "IdeaPad 3 15ITL6",
                BIOS_KEY + "|SystemFamily", "IdeaPad 3 15ITL6"), "Windows 11");
        assertEquals("Lenovo IdeaPad 3 15ITL6", identity.deviceName());
    }

    @Test
    void pcArmadoConTextosDeRellenoUsaLaPlacaBase() {
        DeviceIdentity identity = read(Map.of(
                BIOS_KEY + "|SystemManufacturer", "To Be Filled By O.E.M.",
                BIOS_KEY + "|SystemProductName", "System Product Name",
                BIOS_KEY + "|BaseBoardManufacturer", "ASUSTeK COMPUTER INC.",
                BIOS_KEY + "|BaseBoardProduct", "PRIME Z890-P WIFI"), "Windows 11");
        assertEquals("ASUS", identity.manufacturer());
        assertEquals("ASUS PRIME Z890-P WIFI", identity.deviceName());
    }

    @Test
    void sinDatosNoInventaNada() {
        DeviceIdentity identity = read(Map.of(), "Windows 10");
        assertEquals("", identity.deviceName());
        assertEquals("", identity.processorName());
        assertEquals("Windows 10", identity.operatingSystem());
    }

    @Test
    void enWindowsLeeElProcesadorDelRegistroReal() {
        assumeTrue(System.getProperty("os.name", "").startsWith("Windows"), "Solo en Windows");
        DeviceIdentity identity = new WindowsDeviceIdentityAdapter().read();
        assertFalse(identity.processorName().isEmpty(), "ProcessorNameString siempre existe en Windows");
        assertFalse(identity.operatingSystem().isEmpty());
    }

    private static DeviceIdentity read(Map<String, String> values, String osName) {
        return new WindowsDeviceIdentityAdapter(
                (key, value) -> Optional.ofNullable(values.get(key + "|" + value)), osName).read();
    }
}
