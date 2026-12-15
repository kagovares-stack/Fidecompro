package com.fidecompro.vista;

import com.fidecompro.cliente.ConexionServidor;
import com.fidecompro.excepciones.CredencialesInvalidasException;
import com.fidecompro.modelo.Usuario;
import com.fidecompro.red.Protocolo;
import java.io.IOException;
import java.awt.Font;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

// HU-01: inicio de sesion con usuario y contrasena. Primero se conecta al servidor
// indicado y luego el servidor valida las credenciales contra la base de datos.
public class VentanaLogin extends VentanaBase {

    // Se recuerda el ultimo servidor usado mientras la aplicacion este abierta
    private static String ultimoServidor = Protocolo.SERVIDOR_POR_DEFECTO;

    private JTextField campoServidor;
    private JTextField campoUsuario;
    private JPasswordField campoContrasena;
    private JLabel etiquetaError;
    private JButton botonIngresar;

    public VentanaLogin() {
        super("Inicio de sesión");
        initComponents();
    }

    private void initComponents() {
        getContentPane().setBackground(Estilo.AZUL_FONDO);
        setLayout(new GridBagLayout());

        JLabel marca = Estilo.titulo("Fidecompro", 30);
        marca.setForeground(Estilo.AZUL);

        campoServidor = Estilo.campoTexto();
        campoServidor.setText(ultimoServidor);
        campoServidor.setToolTipText("localhost o la dirección IP de la computadora del servidor");
        campoUsuario = Estilo.campoTexto();
        campoContrasena = new JPasswordField(20);
        Estilo.estilizarCampo(campoContrasena);

        botonIngresar = Estilo.botonPrimario("Ingresar");
        botonIngresar.addActionListener(evt -> botonIngresarActionPerformed());

        etiquetaError = new JLabel();
        etiquetaError.setOpaque(true);
        etiquetaError.setBackground(Estilo.ROJO_FONDO);
        etiquetaError.setForeground(Estilo.ROJO);
        etiquetaError.setFont(Estilo.fuente(Font.PLAIN, 13));
        etiquetaError.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        etiquetaError.setVisible(false);

        JPanel tarjeta = Estilo.tarjeta(Estilo.AZUL_CLARO);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Estilo.AZUL_CLARO),
                BorderFactory.createEmptyBorder(36, 40, 36, 40)));
        tarjeta.setLayout(new java.awt.BorderLayout());
        tarjeta.add(Estilo.columna(18,
                Estilo.columna(4, marca, Estilo.textoSecundario("Sistema de facturación e inventario")),
                Estilo.campo("Usuario", campoUsuario),
                Estilo.campo("Contraseña", campoContrasena),
                Estilo.campo("Servidor (puerto " + Protocolo.PUERTO + ")", campoServidor),
                botonIngresar,
                etiquetaError));

        add(tarjeta);
        getRootPane().setDefaultButton(botonIngresar);
    }

    private void botonIngresarActionPerformed() {
        String nombreUsuario = campoUsuario.getText().trim();
        String contrasena = new String(campoContrasena.getPassword());
        String servidor = campoServidor.getText().trim();

        if (nombreUsuario.isEmpty() || contrasena.isEmpty()) {
            mostrarError("Ingrese su usuario y contraseña.");
            return;
        }
        if (servidor.isEmpty()) {
            mostrarError("Indique la dirección del servidor.");
            return;
        }
        ConexionServidor conexion;
        try {
            conexion = new ConexionServidor(servidor);
        } catch (IOException e) {
            mostrarError("<html>No se pudo conectar con el servidor " + servidor + ":" + Protocolo.PUERTO
                    + ".<br>Verifique que el servidor esté abierto.</html>");
            return;
        }
        try {
            Usuario usuario = conexion.iniciarSesion(nombreUsuario, contrasena);
            ultimoServidor = servidor;
            new VentanaMenuPrincipal(conexion, usuario).setVisible(true);
            dispose();
        } catch (CredencialesInvalidasException e) {
            conexion.cerrar();
            mostrarError(e.getMessage());
            campoContrasena.setText("");
            campoContrasena.requestFocus();
        } catch (IOException e) {
            conexion.cerrar();
            mostrarError(e.getMessage());
        }
    }

    private void mostrarError(String mensaje) {
        etiquetaError.setText(mensaje);
        etiquetaError.setVisible(true);
        revalidate();
    }
}
