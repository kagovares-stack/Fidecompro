package com.fidecompro.vista;

import com.fidecompro.cliente.ConexionServidor;
import com.fidecompro.cliente.ExportadorFactura;
import com.fidecompro.modelo.Factura;
import com.fidecompro.util.Formato;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

// HU-12: historial de facturas. El administrador ve todas y el vendedor solo las suyas
// (el filtro lo aplica el servidor). Permite ver el desglose y volver a exportar el archivo.
public class VentanaHistorial extends VentanaModulo {

    private final ConexionServidor servidor;
    private List<Factura> facturasMostradas = new ArrayList<>();

    private JTextField campoBuscar;
    private DefaultTableModel modeloTabla;
    private JTable tablaFacturas;
    private JLabel etiquetaTotales;
    private JTextArea areaDetalle;
    private JButton botonExportar;

    public VentanaHistorial(ConexionServidor servidor, Runnable alVolver) {
        super("Historial de facturas", alVolver);
        this.servidor = servidor;
        initComponents();
        cargarTabla();
    }

    private void initComponents() {
        campoBuscar = new JTextField(22);
        Estilo.estilizarCampo(campoBuscar);
        campoBuscar.addActionListener(evt -> cargarTabla());
        JButton botonBuscar = Estilo.botonPrimario("Buscar");
        botonBuscar.addActionListener(evt -> cargarTabla());
        JPanel busqueda = new JPanel(new BorderLayout(8, 0));
        busqueda.setOpaque(false);
        busqueda.add(campoBuscar, BorderLayout.CENTER);
        busqueda.add(botonBuscar, BorderLayout.EAST);

        String titulo = servidor.getUsuario().puedeVerTodasLasFacturas() ? "Todas las facturas" : "Mis facturas";
        JPanel cabecera = Estilo.columna(14, Estilo.titulo(titulo, 22),
                Estilo.campo("Buscar por número, cédula o nombre del cliente", busqueda));

        modeloTabla = Estilo.modeloTabla("Número", "Fecha", "Cliente", "Vendedor", "Total");
        tablaFacturas = Estilo.tabla(modeloTabla);
        // Numero, fecha, vendedor y total tienen ancho minimo; el nombre del cliente usa el espacio que sobra
        int[] anchos = {108, 128, 150, 62, 118};
        for (int i = 0; i < anchos.length; i++) {
            tablaFacturas.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
            if (i != 2) {
                tablaFacturas.getColumnModel().getColumn(i).setMinWidth(anchos[i]);
            }
        }
        tablaFacturas.getSelectionModel().addListSelectionListener(evt -> {
            if (!evt.getValueIsAdjusting()) {
                mostrarDetalle();
            }
        });
        etiquetaTotales = Estilo.textoSecundario(" ");

        JPanel listado = Estilo.tarjeta(Estilo.BORDE);
        listado.setLayout(new BorderLayout(0, 16));
        listado.add(cabecera, BorderLayout.NORTH);
        listado.add(Estilo.desplazable(tablaFacturas), BorderLayout.CENTER);
        listado.add(etiquetaTotales, BorderLayout.SOUTH);

        areaDetalle = new JTextArea();
        areaDetalle.setEditable(false);
        areaDetalle.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        areaDetalle.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        areaDetalle.setText("Seleccione una factura para ver su desglose.");

        botonExportar = Estilo.botonPrimario("Exportar y abrir archivo");
        botonExportar.setEnabled(false);
        botonExportar.addActionListener(evt -> botonExportarActionPerformed());
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        acciones.setOpaque(false);
        acciones.add(Estilo.textoSecundario("Se guarda en la carpeta facturas"));
        acciones.add(Box.createHorizontalStrut(14));
        acciones.add(botonExportar);

        JPanel detalle = Estilo.tarjeta(Estilo.BORDE);
        detalle.setLayout(new BorderLayout(0, 14));
        detalle.setPreferredSize(new Dimension(620, 0));
        detalle.add(Estilo.titulo("Desglose", 22), BorderLayout.NORTH);
        detalle.add(Estilo.desplazable(areaDetalle), BorderLayout.CENTER);
        detalle.add(acciones, BorderLayout.SOUTH);

        JPanel contenido = new JPanel(new BorderLayout(24, 0));
        contenido.setOpaque(false);
        contenido.add(listado, BorderLayout.CENTER);
        contenido.add(detalle, BorderLayout.EAST);
        setContenido(contenido);
    }

    private void cargarTabla() {
        try {
            facturasMostradas = servidor.listarFacturas(campoBuscar.getText());
        } catch (IOException e) {
            Estilo.error(this, e.getMessage());
            return;
        }
        modeloTabla.setRowCount(0);
        double suma = 0;
        for (Factura f : facturasMostradas) {
            modeloTabla.addRow(new Object[]{f.getNumeroFormateado(), Formato.fechaCorta(f.getFecha()),
                f.getCliente().getNombre(), f.getNombreUsuario(), Estilo.moneda(f.getTotal())});
            suma += f.getTotal();
        }
        etiquetaTotales.setText(facturasMostradas.size() + " facturas · Total facturado: " + Estilo.moneda(suma));
        areaDetalle.setText("Seleccione una factura para ver su desglose.");
        botonExportar.setEnabled(false);
    }

    private void mostrarDetalle() {
        int fila = tablaFacturas.getSelectedRow();
        if (fila < 0) {
            return;
        }
        areaDetalle.setText(ExportadorFactura.generarTexto(facturasMostradas.get(fila)));
        areaDetalle.setCaretPosition(0);
        botonExportar.setEnabled(true);
    }

    // HU-11 y HU-12: vuelve a generar el archivo de una factura ya emitida
    private void botonExportarActionPerformed() {
        int fila = tablaFacturas.getSelectedRow();
        if (fila < 0) {
            return;
        }
        try {
            File archivo = ExportadorFactura.exportar(facturasMostradas.get(fila));
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(archivo);
            } else {
                Estilo.exito(this, "Archivo guardado en:\n" + archivo.getAbsolutePath());
            }
        } catch (IOException | UnsupportedOperationException e) {
            Estilo.error(this, "No se pudo exportar la factura: " + e.getMessage());
        }
    }
}
