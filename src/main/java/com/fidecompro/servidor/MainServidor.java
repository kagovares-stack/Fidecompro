package com.fidecompro.servidor;

import com.fidecompro.vista.Estilo;
import javax.swing.SwingUtilities;

// Punto de entrada del servidor. Se ejecuta primero y una sola vez;
// despues se abren uno o varios clientes con com.fidecompro.Main.
public class MainServidor {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Estilo.aplicarLookAndFeel();
            VentanaServidor ventana = new VentanaServidor();
            ventana.setVisible(true);
            ventana.iniciarServidor();
        });
    }
}
