package com.fidecompro.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Formatos de montos y fechas que comparten las ventanas y la factura exportada
public class Formato {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm");

    public static String moneda(double monto) {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols();
        simbolos.setGroupingSeparator(' ');
        simbolos.setDecimalSeparator(',');
        return new DecimalFormat("₡#,##0.00", simbolos).format(monto);
    }

    public static String porcentaje(double tasa) {
        return Math.round(tasa * 100) + " %";
    }

    public static String fechaHora(LocalDateTime fecha) {
        return fecha.format(FECHA_HORA);
    }

    // Para columnas angostas de las tablas
    public static String fechaCorta(LocalDateTime fecha) {
        return fecha.format(FECHA_CORTA);
    }
}
