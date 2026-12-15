package com.fidecompro.cliente;

import com.fidecompro.excepciones.AccesoDenegadoException;
import com.fidecompro.excepciones.CredencialesInvalidasException;
import com.fidecompro.excepciones.DatoInvalidoException;
import com.fidecompro.excepciones.ProductoNoEncontradoException;
import com.fidecompro.excepciones.StockInsuficienteException;
import com.fidecompro.modelo.Cliente;
import com.fidecompro.modelo.Factura;
import com.fidecompro.modelo.Producto;
import com.fidecompro.modelo.Usuario;
import com.fidecompro.red.Accion;
import com.fidecompro.red.Peticion;
import com.fidecompro.red.Protocolo;
import com.fidecompro.red.Respuesta;
import com.fidecompro.red.Resumen;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

// Lado cliente de la comunicacion. Mantiene un socket abierto con el servidor durante
// toda la sesion y ofrece un metodo por cada operacion. El cliente nunca toca la base
// de datos: todo pasa por el servidor.
public class ConexionServidor {

    private final String servidor;
    private final Socket socket;
    private final ObjectOutputStream salida;
    private final ObjectInputStream entrada;
    private Usuario usuario;

    public ConexionServidor(String servidor) throws IOException {
        this.servidor = servidor;
        socket = new Socket();
        socket.connect(new InetSocketAddress(servidor, Protocolo.PUERTO), Protocolo.TIEMPO_ESPERA_MS);
        socket.setSoTimeout(Protocolo.TIEMPO_ESPERA_MS);
        // La salida se crea y se vacia antes que la entrada, igual que en el servidor
        salida = new ObjectOutputStream(socket.getOutputStream());
        salida.flush();
        entrada = new ObjectInputStream(socket.getInputStream());
    }

    // ---------- Sesion (HU-01 y HU-02) ----------
    public Usuario iniciarSesion(String nombreUsuario, String contrasena)
            throws CredencialesInvalidasException, IOException {
        usuario = enviar(Accion.INICIAR_SESION, nombreUsuario, contrasena)
                .siFallo(CredencialesInvalidasException.class).getDato();
        return usuario;
    }

    public void cerrarSesion() {
        try {
            enviar(Accion.CERRAR_SESION);
        } catch (IOException e) {
            // Si el servidor ya no responde igual se cierra el socket
        }
        cerrar();
    }

    public void cerrar() {
        try {
            socket.close();
        } catch (IOException e) {
            // Ya estaba cerrado
        }
    }

    // ---------- Usuarios (HU-03) ----------
    public List<Usuario> listarUsuarios() throws AccesoDenegadoException, IOException {
        return enviar(Accion.LISTAR_USUARIOS).siFallo(AccesoDenegadoException.class).getDato();
    }

    public void crearUsuario(Usuario nuevo) throws DatoInvalidoException, AccesoDenegadoException, IOException {
        enviar(Accion.CREAR_USUARIO, nuevo).siFallo(DatoInvalidoException.class)
                .siFallo(AccesoDenegadoException.class).getDato();
    }

    public void cambiarEstadoUsuario(String nombreUsuario, boolean activo)
            throws DatoInvalidoException, AccesoDenegadoException, IOException {
        enviar(Accion.CAMBIAR_ESTADO_USUARIO, nombreUsuario, activo).siFallo(DatoInvalidoException.class)
                .siFallo(AccesoDenegadoException.class).getDato();
    }

    // ---------- Clientes (HU-04 y HU-05) ----------
    public List<Cliente> buscarClientes(String texto) throws IOException {
        return enviar(Accion.BUSCAR_CLIENTES, texto).getDato();
    }

    public void agregarCliente(Cliente nuevo) throws DatoInvalidoException, IOException {
        enviar(Accion.AGREGAR_CLIENTE, nuevo).siFallo(DatoInvalidoException.class).getDato();
    }

    public void actualizarCliente(Cliente editado) throws DatoInvalidoException, IOException {
        enviar(Accion.ACTUALIZAR_CLIENTE, editado).siFallo(DatoInvalidoException.class).getDato();
    }

    // ---------- Productos e inventario (HU-06, HU-07 y HU-08) ----------
    public List<Producto> listarProductos() throws IOException {
        return enviar(Accion.LISTAR_PRODUCTOS).getDato();
    }

    public void agregarProducto(Producto nuevo) throws DatoInvalidoException, AccesoDenegadoException, IOException {
        enviar(Accion.AGREGAR_PRODUCTO, nuevo).siFallo(DatoInvalidoException.class)
                .siFallo(AccesoDenegadoException.class).getDato();
    }

    public Producto registrarEntrada(String codigo, int cantidad) throws DatoInvalidoException,
            ProductoNoEncontradoException, AccesoDenegadoException, IOException {
        return enviar(Accion.REGISTRAR_ENTRADA, codigo, cantidad).siFallo(DatoInvalidoException.class)
                .siFallo(ProductoNoEncontradoException.class).siFallo(AccesoDenegadoException.class).getDato();
    }

    public void cambiarPrecio(String codigo, double precio) throws DatoInvalidoException,
            ProductoNoEncontradoException, AccesoDenegadoException, IOException {
        enviar(Accion.CAMBIAR_PRECIO, codigo, precio).siFallo(DatoInvalidoException.class)
                .siFallo(ProductoNoEncontradoException.class).siFallo(AccesoDenegadoException.class).getDato();
    }

    public List<Producto> listarStockBajo() throws IOException {
        return enviar(Accion.LISTAR_STOCK_BAJO).getDato();
    }

    // ---------- Facturacion (HU-09 a HU-12) ----------
    // Devuelve la factura emitida, con numero, fecha y precios confirmados por el servidor
    public Factura crearFactura(Factura borrador) throws DatoInvalidoException, StockInsuficienteException,
            ProductoNoEncontradoException, IOException {
        return enviar(Accion.CREAR_FACTURA, borrador).siFallo(DatoInvalidoException.class)
                .siFallo(StockInsuficienteException.class).siFallo(ProductoNoEncontradoException.class).getDato();
    }

    public List<Factura> listarFacturas(String texto) throws IOException {
        return enviar(Accion.LISTAR_FACTURAS, texto).getDato();
    }

    public Resumen obtenerResumen() throws IOException {
        return enviar(Accion.RESUMEN).getDato();
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getServidor() {
        return servidor;
    }

    // Envia una peticion y espera su respuesta. Es synchronized porque la ventana y el
    // hilo monitor de inventario comparten este socket: asi nunca se mezclan dos mensajes.
    private synchronized Respuesta enviar(Accion accion, Serializable... datos) throws IOException {
        try {
            salida.writeObject(new Peticion(accion, datos));
            // reset: el objeto se envia completo aunque ya se haya enviado antes con otros datos
            salida.reset();
            salida.flush();
            return (Respuesta) entrada.readObject();
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new IOException("Respuesta inválida del servidor", e);
        } catch (IOException e) {
            cerrar();
            throw new IOException("Se perdió la conexión con el servidor (" + servidor
                    + "). Cierre sesión e ingrese de nuevo.", e);
        }
    }
}
