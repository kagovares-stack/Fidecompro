package com.fidecompro.datos;

import com.fidecompro.excepciones.DatoInvalidoException;
import com.fidecompro.modelo.Cliente;
import com.fidecompro.modelo.TipoCliente;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;

// Operaciones sobre la tabla cliente (HU-04 y HU-05)
public class ClienteDAO {

    private static final String COLUMNAS = "cedula, nombre, correo, telefono, direccion, tipo_cliente";

    // HU-04: la cedula es la llave primaria, por eso no se puede repetir
    public static void agregar(Cliente nuevo) throws SQLException, DatoInvalidoException {
        validar(nuevo);
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement(
                        "INSERT INTO cliente (" + COLUMNAS + ") VALUES (?, ?, ?, ?, ?, ?)")) {
            sentencia.setString(1, nuevo.getCedula().trim());
            sentencia.setString(2, nuevo.getNombre().trim());
            sentencia.setString(3, nuevo.getCorreo().trim());
            sentencia.setString(4, nuevo.getTelefono().trim());
            sentencia.setString(5, nuevo.getDireccion().trim());
            sentencia.setString(6, nuevo.getTipoCliente().name());
            sentencia.executeUpdate();
        } catch (SQLException e) {
            throw traducir(e, "Ya existe un cliente con la cédula " + nuevo.getCedula() + ".");
        }
    }

    // HU-05: actualiza los datos del cliente que tiene la misma cedula
    public static void actualizar(Cliente editado) throws SQLException, DatoInvalidoException {
        validar(editado);
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement("UPDATE cliente SET nombre = ?, correo = ?, "
                        + "telefono = ?, direccion = ?, tipo_cliente = ? WHERE cedula = ?")) {
            sentencia.setString(1, editado.getNombre().trim());
            sentencia.setString(2, editado.getCorreo().trim());
            sentencia.setString(3, editado.getTelefono().trim());
            sentencia.setString(4, editado.getDireccion().trim());
            sentencia.setString(5, editado.getTipoCliente().name());
            sentencia.setString(6, editado.getCedula().trim());
            if (sentencia.executeUpdate() == 0) {
                throw new DatoInvalidoException("No existe un cliente con la cédula " + editado.getCedula() + ".");
            }
        } catch (SQLException e) {
            throw traducir(e, null);
        }
    }

    // HU-05: busca por cedula o nombre; el resultado sale ordenado por nombre (Comparable de Cliente)
    public static ArrayList<Cliente> buscar(String texto) throws SQLException {
        ArrayList<Cliente> clientes = new ArrayList<>();
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement("SELECT " + COLUMNAS + " FROM cliente "
                        + "WHERE LOWER(cedula) LIKE ? OR LOWER(nombre) LIKE ?")) {
            String filtro = "%" + texto.trim().toLowerCase() + "%";
            sentencia.setString(1, filtro);
            sentencia.setString(2, filtro);
            try (ResultSet fila = sentencia.executeQuery()) {
                while (fila.next()) {
                    clientes.add(leer(fila));
                }
            }
        }
        Collections.sort(clientes);
        return clientes;
    }

    // Se usa dentro de la transaccion de la factura, por eso recibe la conexion
    public static Cliente buscarPorCedula(Connection conexion, String cedula) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(
                "SELECT " + COLUMNAS + " FROM cliente WHERE cedula = ?")) {
            sentencia.setString(1, cedula.trim());
            try (ResultSet fila = sentencia.executeQuery()) {
                return fila.next() ? leer(fila) : null;
            }
        }
    }

    public static int contar() throws SQLException {
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement("SELECT COUNT(*) FROM cliente");
                ResultSet fila = sentencia.executeQuery()) {
            fila.next();
            return fila.getInt(1);
        }
    }

    // Lee un cliente de una fila; tambien lo usa FacturaDAO al leer el historial
    static Cliente leer(ResultSet fila) throws SQLException {
        return new Cliente(fila.getString("cedula"), fila.getString("nombre"), fila.getString("correo"),
                fila.getString("telefono"), fila.getString("direccion"),
                TipoCliente.valueOf(fila.getString("tipo_cliente")));
    }

    private static void validar(Cliente c) throws DatoInvalidoException {
        Validar.requerido(c.getCedula(), "Cédula");
        Validar.requerido(c.getNombre(), "Nombre");
        Validar.correo(c.getCorreo());
        Validar.requerido(c.getTelefono(), "Teléfono");
        Validar.requerido(c.getDireccion(), "Dirección");
        if (c.getTipoCliente() == null) {
            throw new DatoInvalidoException("Seleccione el tipo de cliente.");
        }
    }

    // Convierte los errores conocidos de la base de datos en mensajes claros
    private static SQLException traducir(SQLException e, String mensajeDuplicado) throws DatoInvalidoException {
        if (mensajeDuplicado != null && ConexionBD.esDuplicado(e)) {
            throw new DatoInvalidoException(mensajeDuplicado);
        }
        if (ConexionBD.esTextoMuyLargo(e)) {
            throw new DatoInvalidoException("Uno de los datos es demasiado largo (cédula: máximo 20 caracteres, "
                    + "nombre: 120, dirección: 200).");
        }
        return e;
    }
}
