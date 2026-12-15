package com.fidecompro.servidor;

import com.fidecompro.datos.ClienteDAO;
import com.fidecompro.datos.FacturaDAO;
import com.fidecompro.datos.ProductoDAO;
import com.fidecompro.datos.UsuarioDAO;
import com.fidecompro.excepciones.AccesoDenegadoException;
import com.fidecompro.modelo.Cliente;
import com.fidecompro.modelo.Factura;
import com.fidecompro.modelo.Producto;
import com.fidecompro.modelo.Usuario;
import com.fidecompro.red.Accion;
import com.fidecompro.red.Peticion;
import com.fidecompro.red.Resumen;
import com.fidecompro.red.Respuesta;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.net.SocketException;
import java.sql.SQLException;
import java.util.function.Consumer;

// Hilo del servidor que atiende a un cliente mientras tenga la sesion abierta.
// Lee cada peticion, revisa los permisos del usuario, ejecuta la tarea en la base de
// datos (por medio de los DAO) y devuelve la respuesta por el mismo socket.
public class HiloCliente implements Runnable {

    private final Socket socket;
    private final int id;
    private final Consumer<String> registro;
    private final ServidorFidecompro servidor;
    private final String direccion;
    // Usuario que inicio sesion en esta conexion. El servidor decide los permisos con
    // este objeto y no con lo que diga el cliente.
    private volatile Usuario usuario;

    public HiloCliente(Socket socket, int id, Consumer<String> registro, ServidorFidecompro servidor) {
        this.socket = socket;
        this.id = id;
        this.registro = registro;
        this.servidor = servidor;
        this.direccion = socket.getInetAddress().getHostAddress();
    }

    @Override
    public void run() {
        log("conexión aceptada desde " + direccion);
        // La salida se crea primero (y se vacia) para que el cliente pueda crear su entrada
        try (socket;
                ObjectOutputStream salida = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream entrada = new ObjectInputStream(socket.getInputStream())) {
            boolean seguir = true;
            while (seguir) {
                Peticion peticion = (Peticion) entrada.readObject();
                seguir = peticion.getAccion() != Accion.CERRAR_SESION;
                Respuesta respuesta = procesar(peticion);
                salida.writeObject(respuesta);
                // reset: sin esto Java reenviaria la version vieja de los objetos ya enviados
                salida.reset();
                salida.flush();
            }
        } catch (EOFException | SocketException e) {
            log("el cliente cerró la conexión");
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            log("error de comunicación: " + e.getMessage());
        } finally {
            servidor.conexionCerrada(id);
            log("termina");
        }
    }

    private Respuesta procesar(Peticion peticion) {
        Accion accion = peticion.getAccion();
        log((usuario != null ? usuario.getNombreUsuario() : "sin sesión") + " pide " + accion);
        try {
            Respuesta respuesta = ejecutar(peticion);
            if (accion == Accion.CREAR_FACTURA) {
                Factura f = respuesta.getDato();
                log("factura " + f.getNumeroFormateado() + " emitida para " + f.getCliente().getNombre());
            }
            return respuesta;
        } catch (SQLException e) {
            log("error de base de datos: " + e.getMessage());
            // La excepcion de Derby no se envia tal cual: el cliente no tiene el driver
            return Respuesta.error(new IOException("Error en la base de datos: " + e.getMessage()));
        } catch (IllegalArgumentException e) {
            return Respuesta.error(new IOException("Petición inválida: " + e.getMessage()));
        } catch (Exception e) {
            // Excepciones propias (StockInsuficienteException, DatoInvalidoException...):
            // viajan serializadas y el cliente las vuelve a lanzar
            log("rechazada: " + e.getMessage());
            return Respuesta.error(e);
        }
    }

    private Respuesta ejecutar(Peticion p) throws Exception {
        switch (p.getAccion()) {
            case INICIAR_SESION -> {
                usuario = UsuarioDAO.autenticar(p.getTexto(0), p.getTexto(1));
                log("sesión iniciada por " + usuario.getNombreUsuario() + " (" + usuario.getRol() + ")");
                servidor.sesionIniciada();
                return Respuesta.ok(usuario);
            }
            case CERRAR_SESION -> {
                return Respuesta.ok();
            }
            default -> {
                // Todas las demas acciones necesitan una sesion iniciada
                requiereSesion();
            }
        }
        switch (p.getAccion()) {
            case LISTAR_USUARIOS -> {
                requiereAdministrador(usuario.puedeGestionarUsuarios());
                return Respuesta.ok(UsuarioDAO.listar());
            }
            case CREAR_USUARIO -> {
                requiereAdministrador(usuario.puedeGestionarUsuarios());
                UsuarioDAO.agregar(p.getDato(0, Usuario.class));
                return Respuesta.ok();
            }
            case CAMBIAR_ESTADO_USUARIO -> {
                requiereAdministrador(usuario.puedeGestionarUsuarios());
                String nombreUsuario = p.getTexto(0);
                if (nombreUsuario.equalsIgnoreCase(usuario.getNombreUsuario())) {
                    throw new AccesoDenegadoException("No puede desactivar su propio usuario.");
                }
                UsuarioDAO.cambiarEstado(nombreUsuario, p.getDato(1, Boolean.class));
                return Respuesta.ok();
            }
            case BUSCAR_CLIENTES -> {
                return Respuesta.ok(ClienteDAO.buscar(p.getTexto(0)));
            }
            case AGREGAR_CLIENTE -> {
                ClienteDAO.agregar(p.getDato(0, Cliente.class));
                return Respuesta.ok();
            }
            case ACTUALIZAR_CLIENTE -> {
                ClienteDAO.actualizar(p.getDato(0, Cliente.class));
                return Respuesta.ok();
            }
            case LISTAR_PRODUCTOS -> {
                return Respuesta.ok(ProductoDAO.listar());
            }
            case AGREGAR_PRODUCTO -> {
                requiereAdministrador(usuario.puedeGestionarInventario());
                ProductoDAO.agregar(p.getDato(0, Producto.class));
                return Respuesta.ok();
            }
            case REGISTRAR_ENTRADA -> {
                requiereAdministrador(usuario.puedeGestionarInventario());
                return Respuesta.ok(ProductoDAO.registrarEntrada(p.getTexto(0), p.getDato(1, Integer.class)));
            }
            case CAMBIAR_PRECIO -> {
                requiereAdministrador(usuario.puedeGestionarInventario());
                ProductoDAO.cambiarPrecio(p.getTexto(0), p.getDato(1, Double.class));
                return Respuesta.ok();
            }
            case LISTAR_STOCK_BAJO -> {
                return Respuesta.ok(ProductoDAO.listarStockBajo());
            }
            case CREAR_FACTURA -> {
                // El vendedor de la factura es siempre el usuario de esta sesion
                return Respuesta.ok(FacturaDAO.registrar(p.getDato(0, Factura.class), usuario));
            }
            case LISTAR_FACTURAS -> {
                return Respuesta.ok(FacturaDAO.listar(p.getTexto(0), filtroVendedor()));
            }
            case RESUMEN -> {
                double[] hoy = FacturaDAO.resumenDeHoy(filtroVendedor());
                return Respuesta.ok(new Resumen(ClienteDAO.contar(), ProductoDAO.contar(),
                        ProductoDAO.listarStockBajo().size(), (int) hoy[0], hoy[1]));
            }
            default -> throw new IllegalArgumentException("Acción desconocida: " + p.getAccion());
        }
    }

    // HU-12: el administrador ve todas las facturas y el vendedor solo las suyas (polimorfismo)
    private String filtroVendedor() {
        return usuario.puedeVerTodasLasFacturas() ? null : usuario.getNombreUsuario();
    }

    private void requiereSesion() throws AccesoDenegadoException {
        if (usuario == null) {
            throw new AccesoDenegadoException("Debe iniciar sesión primero.");
        }
    }

    private void requiereAdministrador(boolean permitido) throws AccesoDenegadoException {
        if (!permitido) {
            throw new AccesoDenegadoException("Su rol (" + usuario.getRol() + ") no tiene permiso para esta acción.");
        }
    }

    public String getDescripcion() {
        Usuario u = usuario;
        return "Cliente " + id + ": " + (u != null ? u.getNombreUsuario() + " (" + u.getRol() + ")" : "sin sesión")
                + " desde " + direccion;
    }

    void cerrar() {
        try {
            socket.close();
        } catch (IOException e) {
            // El socket ya estaba cerrado
        }
    }

    private void log(String mensaje) {
        registro.accept("Cliente " + id + ": " + mensaje);
    }
}
