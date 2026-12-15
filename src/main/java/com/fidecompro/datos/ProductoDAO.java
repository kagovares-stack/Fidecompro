package com.fidecompro.datos;

import com.fidecompro.excepciones.DatoInvalidoException;
import com.fidecompro.excepciones.ProductoNoEncontradoException;
import com.fidecompro.excepciones.StockInsuficienteException;
import com.fidecompro.modelo.Producto;
import com.fidecompro.modelo.ProductoAlimenticio;
import com.fidecompro.modelo.ProductoElectronico;
import com.fidecompro.modelo.ProductoLimpieza;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

// Operaciones sobre la tabla producto y sus tablas por tipo (HU-06, HU-07, HU-08 y HU-10)
public class ProductoDAO {

    // Une la tabla padre con la tabla de cada subclase; solo una de las tres trae datos por fila
    private static final String CONSULTA = "SELECT p.codigo, p.tipo, p.nombre, p.precio, p.stock, p.stock_minimo, "
            + "a.fecha_vencimiento, a.canasta_basica, l.presentacion, l.es_toxico, e.marca, e.garantia_meses "
            + "FROM producto p "
            + "LEFT JOIN producto_alimenticio a ON a.codigo = p.codigo "
            + "LEFT JOIN producto_limpieza l ON l.codigo = p.codigo "
            + "LEFT JOIN producto_electronico e ON e.codigo = p.codigo ";

    public static ArrayList<Producto> listar() throws SQLException {
        return consultar(CONSULTA + "ORDER BY p.codigo");
    }

    // HU-08: productos por debajo de su stock minimo
    public static ArrayList<Producto> listarStockBajo() throws SQLException {
        return consultar(CONSULTA + "WHERE p.stock < p.stock_minimo ORDER BY p.codigo");
    }

    public static Producto buscar(Connection conexion, String codigo) throws SQLException, ProductoNoEncontradoException {
        try (PreparedStatement sentencia = conexion.prepareStatement(CONSULTA + "WHERE p.codigo = ?")) {
            sentencia.setString(1, normalizar(codigo));
            try (ResultSet fila = sentencia.executeQuery()) {
                if (!fila.next()) {
                    throw new ProductoNoEncontradoException(codigo);
                }
                return leer(fila);
            }
        }
    }

    // HU-06: guarda el producto en la tabla padre y en la de su tipo dentro de una transaccion
    public static void agregar(Producto nuevo) throws SQLException, DatoInvalidoException {
        Validar.requerido(nuevo.getCodigo(), "Código");
        Validar.requerido(nuevo.getNombre(), "Nombre");
        Validar.positivo(nuevo.getPrecio(), "Precio");
        Validar.noNegativo(nuevo.getStock(), "Stock inicial");
        Validar.noNegativo(nuevo.getStockMinimo(), "Stock mínimo");

        String codigo = normalizar(nuevo.getCodigo());
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            conexion.setAutoCommit(false);
            try {
                try (PreparedStatement sentencia = conexion.prepareStatement("INSERT INTO producto "
                        + "(codigo, tipo, nombre, precio, stock, stock_minimo) VALUES (?, ?, ?, ?, ?, ?)")) {
                    sentencia.setString(1, codigo);
                    sentencia.setString(2, tipoEnBD(nuevo));
                    sentencia.setString(3, nuevo.getNombre().trim());
                    sentencia.setDouble(4, nuevo.getPrecio());
                    sentencia.setInt(5, nuevo.getStock());
                    sentencia.setInt(6, nuevo.getStockMinimo());
                    sentencia.executeUpdate();
                }
                insertarDatosDelTipo(conexion, codigo, nuevo);
                conexion.commit();
            } catch (SQLException e) {
                conexion.rollback();
                if (ConexionBD.esDuplicado(e)) {
                    throw new DatoInvalidoException("Ya existe un producto con el código " + codigo + ".");
                }
                if (ConexionBD.esTextoMuyLargo(e)) {
                    throw new DatoInvalidoException("Uno de los datos es demasiado largo (código: máximo 15 caracteres).");
                }
                throw e;
            }
        }
    }

    // HU-07: suma unidades al stock y devuelve el producto actualizado
    public static Producto registrarEntrada(String codigo, int cantidad)
            throws SQLException, DatoInvalidoException, ProductoNoEncontradoException {
        Validar.positivo(cantidad, "Unidades que entran");
        try (Connection conexion = ConexionBD.obtenerConexion()) {
            try (PreparedStatement sentencia = conexion.prepareStatement(
                    "UPDATE producto SET stock = stock + ? WHERE codigo = ?")) {
                sentencia.setInt(1, cantidad);
                sentencia.setString(2, normalizar(codigo));
                if (sentencia.executeUpdate() == 0) {
                    throw new ProductoNoEncontradoException(codigo);
                }
            }
            return buscar(conexion, codigo);
        }
    }

    // HU-07: cambia el precio; las facturas ya emitidas conservan el precio anterior
    public static void cambiarPrecio(String codigo, double nuevoPrecio)
            throws SQLException, DatoInvalidoException, ProductoNoEncontradoException {
        Validar.positivo(nuevoPrecio, "Nuevo precio");
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement(
                        "UPDATE producto SET precio = ? WHERE codigo = ?")) {
            sentencia.setDouble(1, nuevoPrecio);
            sentencia.setString(2, normalizar(codigo));
            if (sentencia.executeUpdate() == 0) {
                throw new ProductoNoEncontradoException(codigo);
            }
        }
    }

    // HU-10: rebaja el stock solo si alcanza. La condicion "stock >= ?" va en el mismo UPDATE,
    // asi la base de datos bloquea la fila y dos vendedores facturando el mismo producto
    // al mismo tiempo nunca pueden dejar el stock en negativo.
    static void descontarStock(Connection conexion, Producto producto, int cantidad)
            throws SQLException, StockInsuficienteException, ProductoNoEncontradoException {
        try (PreparedStatement sentencia = conexion.prepareStatement(
                "UPDATE producto SET stock = stock - ? WHERE codigo = ? AND stock >= ?")) {
            sentencia.setInt(1, cantidad);
            sentencia.setString(2, producto.getCodigo());
            sentencia.setInt(3, cantidad);
            if (sentencia.executeUpdate() == 0) {
                // Se vuelve a leer para informar cuantas unidades quedan realmente
                throw new StockInsuficienteException(producto.getNombre(), buscar(conexion, producto.getCodigo()).getStock());
            }
        }
    }

    public static int contar() throws SQLException {
        return consultar(CONSULTA).size();
    }

    private static ArrayList<Producto> consultar(String sql) throws SQLException {
        ArrayList<Producto> productos = new ArrayList<>();
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement(sql);
                ResultSet fila = sentencia.executeQuery()) {
            while (fila.next()) {
                productos.add(leer(fila));
            }
        }
        return productos;
    }

    // Segun la columna tipo se crea la subclase correspondiente
    private static Producto leer(ResultSet fila) throws SQLException {
        String codigo = fila.getString("codigo");
        String nombre = fila.getString("nombre");
        double precio = fila.getDouble("precio");
        int stock = fila.getInt("stock");
        int minimo = fila.getInt("stock_minimo");
        return switch (fila.getString("tipo")) {
            case "ALIMENTICIO" -> new ProductoAlimenticio(codigo, nombre, precio, stock, minimo,
                    fila.getDate("fecha_vencimiento").toLocalDate(), fila.getBoolean("canasta_basica"));
            case "LIMPIEZA" -> new ProductoLimpieza(codigo, nombre, precio, stock, minimo,
                    fila.getString("presentacion"), fila.getBoolean("es_toxico"));
            default -> new ProductoElectronico(codigo, nombre, precio, stock, minimo,
                    fila.getString("marca"), fila.getInt("garantia_meses"));
        };
    }

    private static String tipoEnBD(Producto producto) {
        return switch (producto) {
            case ProductoAlimenticio a -> "ALIMENTICIO";
            case ProductoLimpieza l -> "LIMPIEZA";
            default -> "ELECTRONICO";
        };
    }

    private static void insertarDatosDelTipo(Connection conexion, String codigo, Producto producto) throws SQLException {
        PreparedStatement sentencia;
        switch (producto) {
            case ProductoAlimenticio a -> {
                sentencia = conexion.prepareStatement("INSERT INTO producto_alimenticio "
                        + "(codigo, fecha_vencimiento, canasta_basica) VALUES (?, ?, ?)");
                sentencia.setDate(2, Date.valueOf(a.getFechaVencimiento()));
                sentencia.setBoolean(3, a.isCanastaBasica());
            }
            case ProductoLimpieza l -> {
                sentencia = conexion.prepareStatement("INSERT INTO producto_limpieza "
                        + "(codigo, presentacion, es_toxico) VALUES (?, ?, ?)");
                sentencia.setString(2, l.getPresentacion());
                sentencia.setBoolean(3, l.isEsToxico());
            }
            case ProductoElectronico e -> {
                sentencia = conexion.prepareStatement("INSERT INTO producto_electronico "
                        + "(codigo, marca, garantia_meses) VALUES (?, ?, ?)");
                sentencia.setString(2, e.getMarca());
                sentencia.setInt(3, e.getGarantiaMeses());
            }
            default -> throw new IllegalArgumentException("Tipo de producto desconocido");
        }
        try (sentencia) {
            sentencia.setString(1, codigo);
            sentencia.executeUpdate();
        }
    }

    // Los codigos se guardan en mayuscula para que "a-1001" y "A-1001" sean el mismo
    private static String normalizar(String codigo) {
        return codigo.trim().toUpperCase();
    }
}
