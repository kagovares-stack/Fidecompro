package com.fidecompro.red;

import java.io.Serializable;

// Indicadores que se muestran en el menu principal
public record Resumen(int clientes, int productos, int stockBajo, int facturasHoy, double ventasHoy)
        implements Serializable {
}
