package com.mace.domain.port.out;

import com.mace.domain.model.DeviceIdentity;

/**
 * Puerto de salida de solo lectura con la identidad del equipo. No forma parte del sondeo de
 * telemetría: se consulta una vez al abrir la aplicación.
 */
public interface DeviceIdentityPort {

    /** @return la identidad conocida; los datos que no se puedan leer quedan vacíos */
    DeviceIdentity read();
}
