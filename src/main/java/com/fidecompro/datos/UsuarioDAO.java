package com.fidecompro.datos;

import com.fidecompro.excepciones.CredencialesInvalidasException;
import com.fidecompro.excepciones.DatoInvalidoException;
import com.fidecompro.modelo.Administrador;
import com.fidecompro.modelo.Usuario;
import com.fidecompro.modelo.Vendedor;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;

// Operaciones sobre la tabla usuario (HU-01 y HU-03)
public class UsuarioDAO {

    private static final int LARGO_MINIMO_CONTRASENA = 6;
    private static final String COLUMNAS = "nombre_usuario, cedula, nombre, rol, activo";

    // HU-01: compara el hash de la contrasena con el guardado en la base de datos
    public static Usuario autenticar(String nombreUsuario, String contrasena)
            throws SQLException, CredencialesInvalidasException {
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement("SELECT " + COLUMNAS
                        + " FROM usuario WHERE nombre_usuario = ? AND contrasena_hash = ?")) {
            sentencia.setString(1, normalizar(nombreUsuario));
            sentencia.setString(2, hash(contrasena));
            try (ResultSet fila = sentencia.executeQuery()) {
                if (!fila.next()) {
                    throw new CredencialesInvalidasException("Usuario o contraseña inválidos");
                }
                Usuario usuario = leer(fila);
                if (!usuario.isActivo()) {
                    throw new CredencialesInvalidasException("El usuario está inactivo. Consulte con un administrador.");
                }
                return usuario;
            }
        }
    }

    public static ArrayList<Usuario> listar() throws SQLException {
        ArrayList<Usuario> usuarios = new ArrayList<>();
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement("SELECT " + COLUMNAS
                        + " FROM usuario ORDER BY rol, nombre_usuario");
                ResultSet fila = sentencia.executeQuery()) {
            while (fila.next()) {
                usuarios.add(leer(fila));
            }
        }
        return usuarios;
    }

    // HU-03: nombre de usuario unico y contrasena de al menos 6 caracteres
    public static void agregar(Usuario nuevo) throws SQLException, DatoInvalidoException {
        Validar.requerido(nuevo.getCedula(), "Cédula");
        Validar.requerido(nuevo.getNombre(), "Nombre completo");
        Validar.requerido(nuevo.getNombreUsuario(), "Usuario");
        if (nuevo.getNombreUsuario().contains(" ")) {
            throw new DatoInvalidoException("El nombre de usuario no puede tener espacios.");
        }
        if (nuevo.getContrasena() == null || nuevo.getContrasena().length() < LARGO_MINIMO_CONTRASENA) {
            throw new DatoInvalidoException("La contraseña debe tener al menos " + LARGO_MINIMO_CONTRASENA + " caracteres.");
        }
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement("INSERT INTO usuario "
                        + "(nombre_usuario, cedula, nombre, contrasena_hash, rol, activo) VALUES (?, ?, ?, ?, ?, TRUE)")) {
            sentencia.setString(1, normalizar(nuevo.getNombreUsuario()));
            sentencia.setString(2, nuevo.getCedula().trim());
            sentencia.setString(3, nuevo.getNombre().trim());
            sentencia.setString(4, hash(nuevo.getContrasena()));
            // getRol() es polimorfico: "Administrador" o "Vendedor"
            sentencia.setString(5, nuevo.getRol().toUpperCase());
            sentencia.executeUpdate();
        } catch (SQLException e) {
            if (ConexionBD.esDuplicado(e)) {
                throw new DatoInvalidoException("El nombre de usuario '" + nuevo.getNombreUsuario() + "' ya existe.");
            }
            if (ConexionBD.esTextoMuyLargo(e)) {
                throw new DatoInvalidoException("Uno de los datos es demasiado largo (usuario: máximo 30 caracteres).");
            }
            throw e;
        }
    }

    public static void cambiarEstado(String nombreUsuario, boolean activo) throws SQLException, DatoInvalidoException {
        try (Connection conexion = ConexionBD.obtenerConexion();
                PreparedStatement sentencia = conexion.prepareStatement(
                        "UPDATE usuario SET activo = ? WHERE nombre_usuario = ?")) {
            sentencia.setBoolean(1, activo);
            sentencia.setString(2, normalizar(nombreUsuario));
            if (sentencia.executeUpdate() == 0) {
                throw new DatoInvalidoException("No existe el usuario " + nombreUsuario + ".");
            }
        }
    }

    // Se crea la subclase que corresponde al rol guardado. La contrasena no se lee.
    private static Usuario leer(ResultSet fila) throws SQLException {
        String nombreUsuario = fila.getString("nombre_usuario");
        String cedula = fila.getString("cedula");
        String nombre = fila.getString("nombre");
        Usuario usuario = "ADMINISTRADOR".equals(fila.getString("rol"))
                ? new Administrador(cedula, nombre, nombreUsuario, null)
                : new Vendedor(cedula, nombre, nombreUsuario, null);
        usuario.setActivo(fila.getBoolean("activo"));
        return usuario;
    }

    // Los nombres de usuario no distinguen mayusculas
    private static String normalizar(String nombreUsuario) {
        return nombreUsuario.trim().toLowerCase();
    }

    // Hash SHA-256 en hexadecimal: la contrasena nunca se guarda en texto plano
    static String hash(String contrasena) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(contrasena.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexadecimal = new StringBuilder();
            for (byte b : bytes) {
                hexadecimal.append(String.format("%02x", b));
            }
            return hexadecimal.toString();
        } catch (NoSuchAlgorithmException e) {
            // Toda maquina virtual de Java trae SHA-256
            throw new IllegalStateException(e);
        }
    }
}
