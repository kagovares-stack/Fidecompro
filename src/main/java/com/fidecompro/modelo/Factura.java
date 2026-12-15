package com.fidecompro.modelo;

import com.fidecompro.excepciones.DatoInvalidoException;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// HU-09: factura de un cliente. El cliente la arma como borrador (cliente + productos)
// y el servidor la completa con el numero, la fecha y los precios de la base de datos.
public class Factura implements Serializable {

    private static final long serialVersionUID = 1L;

    private int numero;
    private LocalDateTime fecha;
    private final Cliente cliente;
    private String nombreUsuario;
    private String nombreVendedor;
    private final double porcentajeDescuento;
    private final ArrayList<LineaFactura> lineas = new ArrayList<>();

    // El descuento depende del tipo de cliente (mayorista o detallista)
    public Factura(Cliente cliente) {
        this(cliente, cliente.getTipoCliente().getPorcentajeDescuento());
    }

    // Al leer una factura guardada se usa el descuento que tenia cuando se emitio
    public Factura(Cliente cliente, double porcentajeDescuento) {
        this.cliente = cliente;
        this.porcentajeDescuento = porcentajeDescuento;
    }

    // Si el producto ya esta en la factura se suman las unidades en la misma linea
    public void agregarLinea(Producto producto, int cantidad) throws DatoInvalidoException {
        if (cantidad <= 0) {
            throw new DatoInvalidoException("La cantidad debe ser mayor que cero.");
        }
        for (LineaFactura linea : lineas) {
            if (linea.getCodigoProducto().equalsIgnoreCase(producto.getCodigo())) {
                linea.sumarCantidad(cantidad);
                return;
            }
        }
        lineas.add(new LineaFactura(producto, cantidad));
    }

    public void agregarLinea(LineaFactura linea) {
        lineas.add(linea);
    }

    public void quitarLinea(int indice) {
        lineas.remove(indice);
    }

    // Unidades de un producto que ya estan en la factura (para validar contra el stock)
    public int cantidadDe(String codigoProducto) {
        for (LineaFactura linea : lineas) {
            if (linea.getCodigoProducto().equalsIgnoreCase(codigoProducto)) {
                return linea.getCantidad();
            }
        }
        return 0;
    }

    public double getSubtotal() {
        double suma = 0;
        for (LineaFactura linea : lineas) {
            suma += linea.getSubtotal();
        }
        return redondear(suma);
    }

    public double getDescuento() {
        return redondear(getSubtotal() * porcentajeDescuento);
    }

    public double getImpuesto() {
        double suma = 0;
        for (LineaFactura linea : lineas) {
            suma += linea.calcularImpuesto(porcentajeDescuento);
        }
        return redondear(suma);
    }

    public double getTotal() {
        return redondear(getSubtotal() - getDescuento() + getImpuesto());
    }

    // Los montos se manejan con dos decimales, igual que en la base de datos
    static double redondear(double monto) {
        return Math.round(monto * 100) / 100.0;
    }

    public String getNumeroFormateado() {
        return String.format("FAC-%06d", numero);
    }

    public boolean estaVacia() {
        return lineas.isEmpty();
    }

    public List<LineaFactura> getLineas() {
        return Collections.unmodifiableList(lineas);
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public double getPorcentajeDescuento() {
        return porcentajeDescuento;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getNombreVendedor() {
        return nombreVendedor;
    }

    public void setVendedor(String nombreUsuario, String nombreVendedor) {
        this.nombreUsuario = nombreUsuario;
        this.nombreVendedor = nombreVendedor;
    }
}
