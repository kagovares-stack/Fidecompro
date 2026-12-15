package com.fidecompro.servidor;

import com.fidecompro.datos.ConexionBD;
import com.fidecompro.red.Protocolo;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

// Servidor en escucha constante. Cada cliente que se conecta se atiende en su propio
// hilo (HiloCliente) tomado de un pool, asi varios vendedores trabajan al mismo tiempo.
public class ServidorFidecompro implements Runnable {

    private final Consumer<String> registro;
    private final Runnable alCambiarConexiones;
    // Coleccion concurrente: los hilos de los clientes la modifican mientras la ventana la lee
    private final Map<Integer, HiloCliente> conexiones = new ConcurrentHashMap<>();
    private ServerSocket servidor;
    private ExecutorService ejecutor;
    private int siguienteId = 0;
    private volatile boolean activo = false;

    // registro: donde se escriben los mensajes (la ventana del servidor)
    // alCambiarConexiones: se llama cuando un cliente se conecta, inicia sesion o se desconecta
    public ServidorFidecompro(Consumer<String> registro, Runnable alCambiarConexiones) {
        this.registro = registro;
        this.alCambiarConexiones = alCambiarConexiones;
    }

    public void iniciar() throws IOException {
        // Antes de aceptar clientes se prepara la base de datos
        try {
            if (ConexionBD.inicializar()) {
                registro.accept("Base de datos creada con las tablas y los datos de ejemplo");
            } else {
                registro.accept("Base de datos Java DB 'basedatos-fidecompro' lista");
            }
        } catch (SQLException e) {
            throw new IOException("No se pudo abrir la base de datos: " + e.getMessage(), e);
        }
        servidor = new ServerSocket(Protocolo.PUERTO);
        ejecutor = Executors.newCachedThreadPool();
        activo = true;
        // El ciclo de escucha corre en su propio hilo para no bloquear la ventana
        ejecutor.submit(this);
    }

    @Override
    public void run() {
        registro.accept("Servidor escuchando en el puerto " + Protocolo.PUERTO);
        while (activo) {
            try {
                Socket socket = servidor.accept();
                int id = ++siguienteId;
                HiloCliente hilo = new HiloCliente(socket, id, registro, this);
                conexiones.put(id, hilo);
                alCambiarConexiones.run();
                ejecutor.submit(hilo);
            } catch (IOException e) {
                // Al detener el servidor, accept() termina con una excepcion esperada
                if (activo) {
                    registro.accept("Error aceptando una conexión: " + e.getMessage());
                }
            }
        }
        registro.accept("Servidor detenido");
    }

    // Lo llama cada HiloCliente cuando su cliente inicia sesion
    void sesionIniciada() {
        alCambiarConexiones.run();
    }

    // Lo llama cada HiloCliente al terminar
    void conexionCerrada(int id) {
        conexiones.remove(id);
        alCambiarConexiones.run();
    }

    // Descripcion de los clientes conectados para mostrarla en la ventana
    public List<String> getConexiones() {
        List<String> lista = new ArrayList<>();
        for (HiloCliente hilo : conexiones.values()) {
            lista.add(hilo.getDescripcion());
        }
        return lista;
    }

    public void detener() {
        activo = false;
        try {
            if (servidor != null) {
                servidor.close();
            }
        } catch (IOException e) {
            registro.accept("Error cerrando el servidor: " + e.getMessage());
        }
        // Se cierran los sockets abiertos para que cada hilo termine
        for (HiloCliente hilo : conexiones.values()) {
            hilo.cerrar();
        }
        if (ejecutor != null) {
            ejecutor.shutdown();
        }
    }

    public boolean isActivo() {
        return activo;
    }
}
