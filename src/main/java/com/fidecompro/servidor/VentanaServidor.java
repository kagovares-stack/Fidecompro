package com.fidecompro.servidor;

import com.fidecompro.datos.ConexionBD;
import com.fidecompro.red.Protocolo;
import com.fidecompro.vista.Estilo;
import com.fidecompro.vista.VentanaBase;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

// Ventana del servidor: muestra el estado, las direcciones para conectarse desde
// otra computadora, los clientes conectados y el registro de cada peticion.
public class VentanaServidor extends VentanaBase {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ServidorFidecompro servidor;

    private JLabel etiquetaEstado;
    private JButton botonIniciarDetener;
    private DefaultListModel<String> modeloConexiones;
    private JLabel tituloConexiones;
    private JTextArea areaRegistro;

    public VentanaServidor() {
        super("Servidor");
        setSize(1100, 700);
        setLocationRelativeTo(null);
        // Los mensajes llegan desde varios hilos: se pasan al hilo de Swing con invokeLater
        servidor = new ServidorFidecompro(
                mensaje -> SwingUtilities.invokeLater(() -> registrar(mensaje)),
                () -> SwingUtilities.invokeLater(this::actualizarConexiones));
        initComponents();
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        botonIniciarDetener = Estilo.botonSecundario("Detener servidor");
        botonIniciarDetener.addActionListener(evt -> botonIniciarDetenerActionPerformed());
        add(Estilo.encabezado("Servidor - puerto " + Protocolo.PUERTO, botonIniciarDetener), BorderLayout.NORTH);

        etiquetaEstado = Estilo.titulo("Iniciando...", 20);

        List<Component> lineasDirecciones = new ArrayList<>();
        lineasDirecciones.add(Estilo.textoSecundario("Los clientes se conectan a:"));
        for (String ip : direccionesLocales()) {
            JLabel etiqueta = new JLabel(ip + " : " + Protocolo.PUERTO);
            etiqueta.setFont(Estilo.fuente(Font.BOLD, 15));
            etiqueta.setForeground(Estilo.AZUL);
            lineasDirecciones.add(etiqueta);
        }
        JPanel direcciones = Estilo.columna(4, lineasDirecciones.toArray(new Component[0]));

        modeloConexiones = new DefaultListModel<>();
        JList<String> listaConexiones = new JList<>(modeloConexiones);
        listaConexiones.setFont(Estilo.fuente(Font.PLAIN, 13));
        tituloConexiones = Estilo.titulo("Clientes conectados (0)", 16);

        JPanel estado = Estilo.tarjeta(Estilo.BORDE);
        estado.setLayout(new BorderLayout(0, 16));
        estado.setPreferredSize(new Dimension(360, 0));
        estado.add(Estilo.columna(16,
                Estilo.columna(4, Estilo.textoSecundario("Estado"), etiquetaEstado),
                direcciones,
                Estilo.textoSecundario("Base de datos: Java DB (Derby) embebida"),
                tituloConexiones), BorderLayout.NORTH);
        estado.add(Estilo.desplazable(listaConexiones), BorderLayout.CENTER);

        areaRegistro = new JTextArea();
        areaRegistro.setEditable(false);
        areaRegistro.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        areaRegistro.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JPanel registro = Estilo.tarjeta(Estilo.BORDE);
        registro.setLayout(new BorderLayout(0, 12));
        registro.add(Estilo.titulo("Registro de peticiones", 18), BorderLayout.NORTH);
        registro.add(Estilo.desplazable(areaRegistro), BorderLayout.CENTER);

        JPanel contenido = new JPanel(new BorderLayout(24, 0));
        contenido.setOpaque(false);
        contenido.setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));
        contenido.add(estado, BorderLayout.WEST);
        contenido.add(registro, BorderLayout.CENTER);
        add(contenido, BorderLayout.CENTER);

        // Al cerrar la ventana se detiene el servidor y se apaga la base de datos
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                servidor.detener();
                ConexionBD.apagar();
                dispose();
                System.exit(0);
            }
        });
    }

    public void iniciarServidor() {
        try {
            servidor.iniciar();
            etiquetaEstado.setText("En línea");
            etiquetaEstado.setForeground(Estilo.VERDE);
            botonIniciarDetener.setText("Detener servidor");
        } catch (IOException e) {
            etiquetaEstado.setText("Detenido");
            etiquetaEstado.setForeground(Estilo.ROJO);
            botonIniciarDetener.setText("Iniciar servidor");
            registrar("No se pudo iniciar: " + e.getMessage());
            Estilo.error(this, "No se pudo iniciar el servidor: " + e.getMessage()
                    + "\n¿Hay otro servidor abierto en el puerto " + Protocolo.PUERTO + "?");
        }
    }

    private void botonIniciarDetenerActionPerformed() {
        if (servidor.isActivo()) {
            servidor.detener();
            etiquetaEstado.setText("Detenido");
            etiquetaEstado.setForeground(Estilo.ROJO);
            botonIniciarDetener.setText("Iniciar servidor");
        } else {
            iniciarServidor();
        }
    }

    private void registrar(String mensaje) {
        areaRegistro.append("[" + LocalTime.now().format(HORA) + "] " + mensaje + "\n");
        areaRegistro.setCaretPosition(areaRegistro.getDocument().getLength());
    }

    private void actualizarConexiones() {
        List<String> conexiones = servidor.getConexiones();
        Collections.sort(conexiones);
        modeloConexiones.clear();
        modeloConexiones.addAll(conexiones);
        tituloConexiones.setText("Clientes conectados (" + conexiones.size() + ")");
    }

    // Direcciones IPv4 de esta computadora: localhost y las de la red local
    private static List<String> direccionesLocales() {
        List<String> ips = new ArrayList<>();
        ips.add("localhost");
        try {
            for (NetworkInterface red : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!red.isUp() || red.isLoopback()) {
                    continue;
                }
                for (InetAddress direccion : Collections.list(red.getInetAddresses())) {
                    if (direccion instanceof Inet4Address) {
                        ips.add(direccion.getHostAddress());
                    }
                }
            }
        } catch (SocketException e) {
            // Si no se pueden leer las interfaces se muestra solo localhost
        }
        return ips;
    }
}
