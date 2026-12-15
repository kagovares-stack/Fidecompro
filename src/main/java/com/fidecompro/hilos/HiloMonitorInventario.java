package com.fidecompro.hilos;

import com.fidecompro.cliente.ConexionServidor;
import com.fidecompro.modelo.Producto;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

// HU-08: revisa el inventario en segundo plano cada cierto tiempo y avisa
// cuales productos estan por debajo de su stock minimo. La consulta se hace al
// servidor, asi el administrador ve tambien lo que venden los demas vendedores.
public class HiloMonitorInventario implements Runnable {

    private final ConexionServidor servidor;
    private final int intervaloSegundos;
    private final Consumer<List<Producto>> alRevisar;
    private final Consumer<String> alFallar;
    private volatile boolean activo = true;
    private volatile Thread hilo;

    // alRevisar recibe la lista de productos con stock bajo en cada revision;
    // alFallar recibe el mensaje si el servidor no responde
    public HiloMonitorInventario(ConexionServidor servidor, int intervaloSegundos,
            Consumer<List<Producto>> alRevisar, Consumer<String> alFallar) {
        this.servidor = servidor;
        this.intervaloSegundos = intervaloSegundos;
        this.alRevisar = alRevisar;
        this.alFallar = alFallar;
    }

    @Override
    public void run() {
        hilo = Thread.currentThread();
        while (activo) {
            // La conexion es synchronized: esta peticion no se mezcla con las de las ventanas
            try {
                alRevisar.accept(servidor.listarStockBajo());
            } catch (IOException e) {
                alFallar.accept(e.getMessage());
            }
            try {
                Thread.sleep(intervaloSegundos * 1000L);
            } catch (InterruptedException e) {
                // detener() interrumpe la espera para terminar de inmediato
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    public void detener() {
        activo = false;
        if (hilo != null) {
            hilo.interrupt();
        }
    }

    public boolean isActivo() {
        return activo;
    }
}
