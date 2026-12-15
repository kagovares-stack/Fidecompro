package com.fidecompro.datos;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// Acceso a la base de datos Java DB (Apache Derby) en modo embebido.
// Solo el servidor la usa: los clientes nunca se conectan directo a la base de datos.
// Cada peticion abre su propia conexion y la cierra al terminar, asi varios hilos
// del servidor pueden trabajar al mismo tiempo sin compartir la conexion.
public class ConexionBD {

    // create=true: si la base de datos no existe, Derby la crea en la carpeta del proyecto
    private static final String URL = "jdbc:derby:basedatos-fidecompro;create=true";

    // Codigos SQLState estandar que se traducen a mensajes para el usuario
    private static final String LLAVE_DUPLICADA = "23505";
    private static final String TEXTO_MUY_LARGO = "22001";

    public static Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(URL);
    }

    // Crea las tablas y carga los datos de ejemplo la primera vez.
    // Devuelve true si la base de datos se acaba de crear.
    public static boolean inicializar() throws SQLException, IOException {
        try (Connection conexion = obtenerConexion()) {
            if (existeTabla(conexion, "USUARIO")) {
                return false;
            }
            // Derby permite crear tablas dentro de una transaccion: si algo falla no queda a medias
            conexion.setAutoCommit(false);
            try {
                ejecutarScript(conexion, "/sql/esquema.sql");
                ejecutarScript(conexion, "/sql/datos-iniciales.sql");
                conexion.commit();
            } catch (SQLException | IOException e) {
                conexion.rollback();
                throw e;
            }
            return true;
        }
    }

    // Cierra Derby de forma ordenada al detener el servidor
    public static void apagar() {
        try {
            DriverManager.getConnection("jdbc:derby:;shutdown=true");
        } catch (SQLException e) {
            // Derby siempre lanza una excepcion para confirmar que se apago
        }
    }

    public static boolean esDuplicado(SQLException e) {
        return LLAVE_DUPLICADA.equals(e.getSQLState());
    }

    public static boolean esTextoMuyLargo(SQLException e) {
        return TEXTO_MUY_LARGO.equals(e.getSQLState());
    }

    private static boolean existeTabla(Connection conexion, String tabla) throws SQLException {
        try (ResultSet tablas = conexion.getMetaData().getTables(null, null, tabla, new String[]{"TABLE"})) {
            return tablas.next();
        }
    }

    // Lee un archivo .sql de los recursos del proyecto y ejecuta cada sentencia (separadas por ;)
    private static void ejecutarScript(Connection conexion, String recurso) throws SQLException, IOException {
        InputStream archivo = ConexionBD.class.getResourceAsStream(recurso);
        if (archivo == null) {
            throw new IOException("No se encontró el archivo " + recurso);
        }
        StringBuilder script = new StringBuilder();
        try (BufferedReader lector = new BufferedReader(new InputStreamReader(archivo, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                if (!linea.trim().startsWith("--")) {
                    script.append(linea).append('\n');
                }
            }
        }
        try (Statement sentencia = conexion.createStatement()) {
            for (String sql : script.toString().split(";")) {
                if (!sql.isBlank()) {
                    sentencia.execute(sql.trim());
                }
            }
        }
    }
}
