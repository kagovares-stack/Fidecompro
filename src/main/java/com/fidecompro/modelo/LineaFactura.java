package com.fidecompro.modelo;

import java.io.Serializable;

// Una linea de la factura. Guarda una copia del nombre, precio e IVA del producto
// en el momento de facturar, para que la factura no cambie si despues cambia el precio.
public class LineaFactura implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String codigoProducto;
    private final String nombreProducto;
    private int cantidad;
    private final double precioUnitario;
    private final double tasaImpuesto;

    // Al facturar: la tasa de IVA sale del tipo de producto (polimorfismo de getTasaImpuesto)
    public LineaFactura(Producto producto, int cantidad) {
        this(producto.getCodigo(), producto.getNombre(), cantidad, producto.getPrecio(), producto.getTasaImpuesto());
    }

    // Al leer una factura ya guardada en la base de datos
    public LineaFactura(String codigoProducto, String nombreProducto, int cantidad,
            double precioUnitario, double tasaImpuesto) {
        this.codigoProducto = codigoProducto;
        this.nombreProducto = nombreProducto;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.tasaImpuesto = tasaImpuesto;
    }

    public double getSubtotal() {
        return Factura.redondear(precioUnitario * cantidad);
    }

    // El IVA se calcula sobre el monto ya rebajado con el descuento del cliente
    public double calcularImpuesto(double porcentajeDescuento) {
        return Factura.redondear(getSubtotal() * (1 - porcentajeDescuento) * tasaImpuesto);
    }

    void sumarCantidad(int unidades) {
        cantidad += unidades;
    }

    public String getCodigoProducto() {
        return codigoProducto;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public int getCantidad() {
        return cantidad;
    }

    public double getPrecioUnitario() {
        return precioUnitario;
    }

    public double getTasaImpuesto() {
        return tasaImpuesto;
    }
}
