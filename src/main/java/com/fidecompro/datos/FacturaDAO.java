package com.fidecompro.datos;

import com.fidecompro.excepciones.DatoInvalidoException;
import com.fidecompro.excepciones.ProductoNoEncontradoException;
import com.fidecompro.excepciones.StockInsuficienteException;
import com.fidecompro.modelo.Cliente;
import com.fidecompro.modelo.Factura;
import com.fidecompro.modelo.LineaFactura;
import com.fidecompro.modelo.Producto;
import com.fidecompro.modelo.Usuario;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;

// Operaciones sobre las tablas factura y detalle_factura (HU-09, HU-10 y HU-12)
public class FacturaDAO {

    // HU-09 y HU-10: emite la factura en una sola transaccion.
    // El servidor no confia en los precios que manda el cliente: los vuelve a leer de la
    // base de datos. Si un producto no tiene stock suficiente se deshace todo (rollback)
    // y no queda ni la factura ni ningun descuento de inventario a medias.
    public static Factura registrar(Factura borrador, Usuario vendedor)
            throws SQLException, DatoInvalidoException, StockInsuficienteException, ProductoNoEncontradoException {
        if (borrador.getCliente() == null) {
            throw new DatoInvalidoException("Seleccione el cliente de la factura.");
        }
        if (borrador.estaVacia()) {
            throw new DatoInvalidoException("La factura debe tener al menos un producto.");
        }
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            conexion.setAutoCommit(false);
            try {
                Cliente cliente = ClienteDAO.buscarPorCedula(conexion, borrador.getCliente().getCedula());
                if (cliente == null) {
                    throw new DatoInvalidoException("El cliente " + borrador.getCliente().getCedula() + " no existe.");
                }
                Factura factura = new Factura(cliente);
                factura.setVendedor(vendedor.getNombreUsuario(), vendedor.getNombre());
                factura.setFecha(LocalDateTime.now().withNano(0));
                for (LineaFactura borradorLinea : borrador.getLineas()) {
                    Producto producto = ProductoDAO.buscar(conexion, borradorLinea.getCodigoProducto());
                    ProductoDAO.descontarStock(conexion, producto, borradorLinea.getCantidad());
                    factura.agregarLinea(producto, borradorLinea.getCantidad());
                }
                factura.setNumero(insertarEncabezado(conexion, factura));
                insertarLineas(conexion, factura);
                conexion.commit();
                return factura;
            } catch (SQLException | DatoInvalidoException | StockInsuficienteException
                    | ProductoNoEncontradoException e) {
                conexion.rollback();
                throw e;
            }
        }
    }

    // HU-12: historial de facturas, la mas reciente primero. Filtra por numero, cedula o
    // nombre del cliente. Si soloUsuario no es null, solo devuelve las facturas de ese vendedor.
    public static ArrayList<Factura> listar(String texto, String soloUsuario) throws SQLException {
        String filtro = "%" + texto.trim().toLowerCase() + "%";
        int numero = leerNumero(texto);
        String condicion = "(LOWER(c.nombre) LIKE ? OR LOWER(c.cedula) LIKE ? OR f.numero = ?)"
                + (soloUsuario != null ? " AND f.nombre_usuario = ?" : "");

        LinkedHashMap<Integer, Factura> facturas = new LinkedHashMap<>();
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            try (PreparedStatement sentencia = conexion.prepareStatement(
                    "SELECT f.numero, f.fecha, f.nombre_usuario, f.porcentaje_descuento, u.nombre AS nombre_vendedor, "
                    + "c.cedula, c.nombre, c.correo, c.telefono, c.direccion, c.tipo_cliente "
                    + "FROM factura f JOIN cliente c ON c.cedula = f.cedula_cliente "
                    + "JOIN usuario u ON u.nombre_usuario = f.nombre_usuario "
                    + "WHERE " + condicion + " ORDER BY f.numero DESC")) {
                asignarFiltro(sentencia, filtro, numero, soloUsuario);
                try (ResultSet fila = sentencia.executeQuery()) {
                    while (fila.next()) {
                        Factura f = new Factura(ClienteDAO.leer(fila), fila.getDouble("porcentaje_descuento"));
                        f.setNumero(fila.getInt("numero"));
                        f.setFecha(fila.getTimestamp("fecha").toLocalDateTime());
                        f.setVendedor(fila.getString("nombre_usuario"), fila.getString("nombre_vendedor"));
                        facturas.put(f.getNumero(), f);
                    }
                }
            }
            // Las lineas de todas las facturas encontradas se leen en una sola consulta
            try (PreparedStatement sentencia = conexion.prepareStatement(
                    "SELECT d.numero_factura, d.codigo_producto, d.nombre_producto, d.cantidad, d.precio_unitario, "
                    + "d.tasa_impuesto FROM detalle_factura d WHERE d.numero_factura IN ("
                    + "SELECT f.numero FROM factura f JOIN cliente c ON c.cedula = f.cedula_cliente WHERE "
                    + condicion + ") ORDER BY d.numero_factura, d.linea")) {
                asignarFiltro(sentencia, filtro, numero, soloUsuario);
                try (ResultSet fila = sentencia.executeQuery()) {
                    while (fila.next()) {
                        Factura f = facturas.get(fila.getInt("numero_factura"));
                        if (f != null) {
                            f.agregarLinea(new LineaFactura(fila.getString("codigo_producto"),
                                    fila.getString("nombre_producto"), fila.getInt("cantidad"),
                                    fila.getDouble("precio_unitario"), fila.getDouble("tasa_impuesto")));
                        }
                    }
                }
            }
        }
        return new ArrayList<>(facturas.values());
    }

    // Cantidad y monto de las facturas de hoy (de un vendedor o de todos si soloUsuario es null)
    public static double[] resumenDeHoy(String soloUsuario) throws SQLException {
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement(
                        "SELECT COUNT(*), COALESCE(SUM(total), 0) FROM factura WHERE fecha >= ?"
                        + (soloUsuario != null ? " AND nombre_usuario = ?" : ""))) {
            sentencia.setTimestamp(1, Timestamp.valueOf(LocalDate.now().atStartOfDay()));
            if (soloUsuario != null) {
                sentencia.setString(2, soloUsuario);
            }
            try (ResultSet fila = sentencia.executeQuery()) {
                fila.next();
                return new double[]{fila.getInt(1), fila.getDouble(2)};
            }
        }
    }

    private static int insertarEncabezado(Connection conexion, Factura f) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement("INSERT INTO factura (fecha, cedula_cliente, "
                + "nombre_usuario, porcentaje_descuento, subtotal, descuento, impuesto, total) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            sentencia.setTimestamp(1, Timestamp.valueOf(f.getFecha()));
            sentencia.setString(2, f.getCliente().getCedula());
            sentencia.setString(3, f.getNombreUsuario());
            sentencia.setDouble(4, f.getPorcentajeDescuento());
            sentencia.setDouble(5, f.getSubtotal());
            sentencia.setDouble(6, f.getDescuento());
            sentencia.setDouble(7, f.getImpuesto());
            sentencia.setDouble(8, f.getTotal());
            sentencia.executeUpdate();
            // El numero de factura lo genera la base de datos (columna IDENTITY)
            try (ResultSet llave = sentencia.getGeneratedKeys()) {
                llave.next();
                return llave.getInt(1);
            }
        }
    }

    private static void insertarLineas(Connection conexion, Factura f) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement("INSERT INTO detalle_factura (numero_factura, "
                + "linea, codigo_producto, nombre_producto, cantidad, precio_unitario, tasa_impuesto) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            int numeroLinea = 1;
            for (LineaFactura linea : f.getLineas()) {
                sentencia.setInt(1, f.getNumero());
                sentencia.setInt(2, numeroLinea++);
                sentencia.setString(3, linea.getCodigoProducto());
                sentencia.setString(4, linea.getNombreProducto());
                sentencia.setInt(5, linea.getCantidad());
                sentencia.setDouble(6, linea.getPrecioUnitario());
                sentencia.setDouble(7, linea.getTasaImpuesto());
                // Todas las lineas se envian juntas a la base de datos
                sentencia.addBatch();
            }
            sentencia.executeBatch();
        }
    }

    private static void asignarFiltro(PreparedStatement sentencia, String filtro, int numero, String soloUsuario)
            throws SQLException {
        sentencia.setString(1, filtro);
        sentencia.setString(2, filtro);
        sentencia.setInt(3, numero);
        if (soloUsuario != null) {
            sentencia.setString(4, soloUsuario);
        }
    }

    // Acepta "12", "000012" o "FAC-000012"; si el texto no es un numero devuelve -1 (ninguna factura)
    private static int leerNumero(String texto) {
        String digitos = texto.trim().toUpperCase().replace("FAC-", "");
        try {
            return Integer.parseInt(digitos);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
