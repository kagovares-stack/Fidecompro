package com.fidecompro.red;

// Datos de conexion compartidos por el cliente y el servidor
public class Protocolo {

    public static final String SERVIDOR_POR_DEFECTO = "localhost";
    // No se usa el 5000 porque en macOS lo ocupa el receptor AirPlay
    public static final int PUERTO = 5070;
    // Tiempo maximo para conectarse y para esperar una respuesta del servidor
    public static final int TIEMPO_ESPERA_MS = 15000;
}
