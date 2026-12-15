package com.fidecompro;

import com.fidecompro.vista.Estilo;
import com.fidecompro.vista.VentanaLogin;
import javax.swing.SwingUtilities;

// Punto de entrada del cliente. Antes debe estar abierto el servidor
// (com.fidecompro.servidor.MainServidor). Se pueden abrir varios clientes a la vez.
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Estilo.aplicarLookAndFeel();
            new VentanaLogin().setVisible(true);
        });
    }
}
