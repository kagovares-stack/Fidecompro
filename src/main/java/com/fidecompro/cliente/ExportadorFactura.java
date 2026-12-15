package com.fidecompro.cliente;

import com.fidecompro.modelo.Cliente;
import com.fidecompro.modelo.Factura;
import com.fidecompro.modelo.LineaFactura;
import com.fidecompro.util.Formato;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

// HU-11: genera la "factura fisica", un archivo de texto con el desglose de pago,
// en la carpeta "facturas" de la computadora donde se uso el cliente
public class ExportadorFactura {

    private static final File CARPETA = new File("facturas");
    private static final int ANCHO = 72;

    public static File exportar(Factura factura) throws IOException {
        if (!CARPETA.exists() && !CARPETA.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta " + CARPETA.getAbsolutePath());
        }
        File archivo = new File(CARPETA, factura.getNumeroFormateado() + ".txt");
        try (PrintWriter escritor = new PrintWriter(archivo, StandardCharsets.UTF_8)) {
            escritor.print(generarTexto(factura));
        }
        return archivo;
    }

    // El mismo texto se muestra en el historial (HU-12) y se guarda en el archivo
    public static String generarTexto(Factura f) {
        Cliente c = f.getCliente();
        StringBuilder sb = new StringBuilder();
        linea(sb, '=');
        centrado(sb, "FIDECOMPRO");
        centrado(sb, "Cadena de venta al por mayor");
        linea(sb, '=');
        dato(sb, "Factura", f.getNumeroFormateado());
        dato(sb, "Fecha", Formato.fechaHora(f.getFecha()));
        dato(sb, "Vendedor", f.getNombreVendedor() + " (" + f.getNombreUsuario() + ")");
        linea(sb, '-');
        dato(sb, "Cliente", c.getNombre());
        dato(sb, "Cédula", c.getCedula());
        dato(sb, "Tipo", c.getTipoCliente().getNombre() + " (" + Formato.porcentaje(f.getPorcentajeDescuento())
                + " de descuento)");
        dato(sb, "Teléfono", c.getTelefono());
        dato(sb, "Correo", c.getCorreo());
        dato(sb, "Dirección", c.getDireccion());
        linea(sb, '-');
        sb.append(String.format("%-8s %-24s %5s %12s %5s %13s%n", "Código", "Producto", "Cant.", "Precio unit.",
                "IVA", "Subtotal"));
        linea(sb, '-');
        for (LineaFactura l : f.getLineas()) {
            sb.append(String.format("%-8s %-24s %5d %12s %5s %13s%n", l.getCodigoProducto(),
                    recortar(l.getNombreProducto(), 24), l.getCantidad(), Formato.moneda(l.getPrecioUnitario()),
                    Formato.porcentaje(l.getTasaImpuesto()), Formato.moneda(l.getSubtotal())));
        }
        linea(sb, '-');
        total(sb, "Subtotal", Formato.moneda(f.getSubtotal()));
        total(sb, "Descuento (" + Formato.porcentaje(f.getPorcentajeDescuento()) + ")",
                "-" + Formato.moneda(f.getDescuento()));
        total(sb, "IVA", Formato.moneda(f.getImpuesto()));
        total(sb, "TOTAL A PAGAR", Formato.moneda(f.getTotal()));
        linea(sb, '=');
        centrado(sb, "Gracias por su compra");
        return sb.toString();
    }

    private static void linea(StringBuilder sb, char caracter) {
        sb.append(String.valueOf(caracter).repeat(ANCHO)).append(System.lineSeparator());
    }

    private static void centrado(StringBuilder sb, String texto) {
        sb.append(" ".repeat((ANCHO - texto.length()) / 2)).append(texto).append(System.lineSeparator());
    }

    private static void dato(StringBuilder sb, String etiqueta, String valor) {
        sb.append(String.format("%-11s%s%n", etiqueta + ":", valor));
    }

    private static void total(StringBuilder sb, String etiqueta, String monto) {
        sb.append(String.format("%" + (ANCHO - 16) + "s %15s%n", etiqueta + ":", monto));
    }

    private static String recortar(String texto, int largo) {
        return texto.length() <= largo ? texto : texto.substring(0, largo - 1) + "…";
    }
}
