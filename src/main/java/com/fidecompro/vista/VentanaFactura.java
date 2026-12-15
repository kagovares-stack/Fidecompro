package com.fidecompro.vista;

import com.fidecompro.cliente.ConexionServidor;
import com.fidecompro.cliente.ExportadorFactura;
import com.fidecompro.excepciones.DatoInvalidoException;
import com.fidecompro.excepciones.ProductoNoEncontradoException;
import com.fidecompro.excepciones.StockInsuficienteException;
import com.fidecompro.modelo.Cliente;
import com.fidecompro.modelo.Factura;
import com.fidecompro.modelo.LineaFactura;
import com.fidecompro.modelo.Producto;
import com.fidecompro.util.Formato;
import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

// HU-09: crear la factura de un cliente. HU-10: validar las existencias (aqui como aviso
// rapido y en el servidor de forma definitiva). HU-11: exportar la factura a un archivo.
public class VentanaFactura extends VentanaModulo {

    private final ConexionServidor servidor;
    private List<Producto> productos = new ArrayList<>();
    private Factura factura;

    private JComboBox<Cliente> comboCliente;
    private JLabel etiquetaTipoCliente;
    private JComboBox<Producto> comboProducto;
    private JLabel etiquetaProducto;
    private JTextField campoCantidad;
    private DefaultTableModel modeloTabla;
    private JTable tablaLineas;
    private JLabel valorSubtotal;
    private JLabel etiquetaDescuento;
    private JLabel valorDescuento;
    private JLabel valorImpuesto;
    private JLabel valorTotal;
    private JButton botonEmitir;

    public VentanaFactura(ConexionServidor servidor, Runnable alVolver) {
        super("Nueva factura", alVolver);
        this.servidor = servidor;
        initComponents();
        cargarDatos();
    }

    private void initComponents() {
        comboCliente = Estilo.combo(new Cliente[0]);
        comboCliente.addActionListener(evt -> comboClienteCambio());
        etiquetaTipoCliente = Estilo.textoSecundario(" ");

        comboProducto = Estilo.combo(new Producto[0]);
        comboProducto.addActionListener(evt -> mostrarDatosProducto());
        etiquetaProducto = Estilo.textoSecundario(" ");

        campoCantidad = Estilo.campoTexto();
        campoCantidad.addActionListener(evt -> botonAgregarActionPerformed());
        JButton botonAgregar = Estilo.botonPrimario("Agregar a la factura");
        botonAgregar.addActionListener(evt -> botonAgregarActionPerformed());
        JButton botonActualizar = Estilo.botonSecundario("Actualizar existencias");
        botonActualizar.addActionListener(evt -> cargarProductos());

        JPanel formulario = Estilo.tarjeta(Estilo.BORDE);
        formulario.setLayout(new BorderLayout());
        formulario.setPreferredSize(new Dimension(400, 0));
        formulario.add(Estilo.columna(14,
                Estilo.titulo("Nueva factura", 22),
                Estilo.columna(5, Estilo.campo("Cliente", comboCliente), etiquetaTipoCliente),
                Estilo.columna(5, Estilo.campo("Producto", comboProducto), etiquetaProducto),
                Estilo.campo("Cantidad", campoCantidad),
                botonAgregar,
                botonActualizar,
                Estilo.textoSecundario("<html><body style='width:270px'>Las existencias se confirman en el "
                        + "servidor al emitir la factura, por si otro vendedor vendió el mismo producto.</body></html>")));

        modeloTabla = Estilo.modeloTabla("Código", "Producto", "Cant.", "Precio unit.", "IVA", "Subtotal");
        tablaLineas = Estilo.tabla(modeloTabla);
        int[] anchos = {80, 230, 55, 110, 50, 120};
        for (int i = 0; i < anchos.length; i++) {
            tablaLineas.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }

        JButton botonQuitar = Estilo.botonSecundario("Quitar línea seleccionada");
        botonQuitar.addActionListener(evt -> botonQuitarActionPerformed());
        JPanel accionesTabla = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        accionesTabla.setOpaque(false);
        accionesTabla.add(botonQuitar);

        JPanel detalle = Estilo.tarjeta(Estilo.BORDE);
        detalle.setLayout(new BorderLayout(0, 14));
        detalle.add(Estilo.titulo("Detalle de la factura", 22), BorderLayout.NORTH);
        detalle.add(Estilo.desplazable(tablaLineas), BorderLayout.CENTER);
        detalle.add(accionesTabla, BorderLayout.SOUTH);

        valorSubtotal = montoTotales(false);
        etiquetaDescuento = Estilo.textoSecundario("Descuento");
        valorDescuento = montoTotales(false);
        valorImpuesto = montoTotales(false);
        valorTotal = montoTotales(true);
        JPanel totales = new JPanel(new GridLayout(4, 2, 12, 6));
        totales.setOpaque(false);
        totales.add(Estilo.textoSecundario("Subtotal"));
        totales.add(valorSubtotal);
        totales.add(etiquetaDescuento);
        totales.add(valorDescuento);
        totales.add(Estilo.textoSecundario("IVA"));
        totales.add(valorImpuesto);
        JLabel etiquetaTotal = Estilo.titulo("Total a pagar", 18);
        totales.add(etiquetaTotal);
        totales.add(valorTotal);

        JButton botonCancelar = Estilo.botonSecundario("Vaciar factura");
        botonCancelar.addActionListener(evt -> vaciarFactura());
        botonEmitir = Estilo.botonPrimario("Emitir factura");
        botonEmitir.addActionListener(evt -> botonEmitirActionPerformed());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        botones.setOpaque(false);
        botones.add(botonCancelar);
        botones.add(Box.createHorizontalStrut(12));
        botones.add(botonEmitir);

        JPanel pie = Estilo.tarjeta(Estilo.AZUL_CLARO);
        pie.setLayout(new BorderLayout(32, 0));
        pie.add(totales, BorderLayout.CENTER);
        pie.add(botones, BorderLayout.EAST);

        JPanel derecha = new JPanel(new BorderLayout(0, 20));
        derecha.setOpaque(false);
        derecha.add(detalle, BorderLayout.CENTER);
        derecha.add(pie, BorderLayout.SOUTH);

        JPanel contenido = new JPanel(new BorderLayout(24, 0));
        contenido.setOpaque(false);
        contenido.add(formulario, BorderLayout.WEST);
        contenido.add(derecha, BorderLayout.CENTER);
        setContenido(contenido);
    }

    // Clientes y productos se piden al servidor al abrir la ventana
    private void cargarDatos() {
        try {
            for (Cliente c : servidor.buscarClientes("")) {
                comboCliente.addItem(c);
            }
        } catch (IOException e) {
            Estilo.error(this, e.getMessage());
        }
        cargarProductos();
        comboClienteCambio();
    }

    private void cargarProductos() {
        Object seleccionado = comboProducto.getSelectedItem();
        try {
            productos = servidor.listarProductos();
        } catch (IOException e) {
            Estilo.error(this, e.getMessage());
            return;
        }
        comboProducto.removeAllItems();
        for (Producto p : productos) {
            comboProducto.addItem(p);
        }
        // Se mantiene el producto que estaba elegido (Producto no redefine equals: se compara el codigo)
        if (seleccionado instanceof Producto anterior) {
            for (Producto p : productos) {
                if (p.getCodigo().equals(anterior.getCodigo())) {
                    comboProducto.setSelectedItem(p);
                }
            }
        }
        mostrarDatosProducto();
    }

    // Al cambiar de cliente se rehace la factura con su descuento y se conservan las lineas
    private void comboClienteCambio() {
        Cliente cliente = (Cliente) comboCliente.getSelectedItem();
        if (cliente == null) {
            return;
        }
        Factura nueva = new Factura(cliente);
        if (factura != null) {
            for (LineaFactura linea : factura.getLineas()) {
                nueva.agregarLinea(linea);
            }
        }
        factura = nueva;
        etiquetaTipoCliente.setText(cliente.getTipoCliente().getNombre() + " · "
                + Formato.porcentaje(cliente.getTipoCliente().getPorcentajeDescuento()) + " de descuento · "
                + cliente.getCedula());
        actualizarDetalle();
    }

    private void mostrarDatosProducto() {
        Producto p = (Producto) comboProducto.getSelectedItem();
        if (p == null) {
            etiquetaProducto.setText(" ");
            return;
        }
        etiquetaProducto.setText(Estilo.moneda(p.getPrecio()) + " · IVA " + Formato.porcentaje(p.getTasaImpuesto())
                + " · Disponibles: " + p.getStock());
        etiquetaProducto.setForeground(p.getStock() == 0 ? Estilo.ROJO : Estilo.TEXTO_SECUNDARIO);
    }

    private void botonAgregarActionPerformed() {
        Producto producto = (Producto) comboProducto.getSelectedItem();
        if (factura == null || producto == null) {
            Estilo.aviso(this, "Seleccione el cliente y el producto.");
            return;
        }
        int cantidad;
        try {
            cantidad = Integer.parseInt(campoCantidad.getText().trim());
        } catch (NumberFormatException e) {
            Estilo.aviso(this, "La cantidad debe ser un número entero.");
            return;
        }
        // HU-10: primera validacion con las existencias que se conocen en este momento
        int yaEnFactura = factura.cantidadDe(producto.getCodigo());
        if (cantidad > 0 && yaEnFactura + cantidad > producto.getStock()) {
            Estilo.aviso(this, "Solo hay " + producto.getStock() + " unidades de " + producto.getNombre()
                    + (yaEnFactura > 0 ? " y ya hay " + yaEnFactura + " en la factura." : "."));
            return;
        }
        try {
            factura.agregarLinea(producto, cantidad);
            campoCantidad.setText("");
            actualizarDetalle();
        } catch (DatoInvalidoException e) {
            Estilo.aviso(this, e.getMessage());
        }
    }

    private void botonQuitarActionPerformed() {
        int fila = tablaLineas.getSelectedRow();
        if (fila < 0) {
            Estilo.aviso(this, "Seleccione la línea que desea quitar.");
            return;
        }
        factura.quitarLinea(fila);
        actualizarDetalle();
    }

    // HU-09 y HU-11: el servidor emite la factura y luego se guarda el archivo con el desglose
    private void botonEmitirActionPerformed() {
        if (factura == null || factura.estaVacia()) {
            Estilo.aviso(this, "Agregue al menos un producto a la factura.");
            return;
        }
        int opcion = JOptionPane.showConfirmDialog(this, "¿Emitir la factura de " + factura.getCliente().getNombre()
                + " por " + Estilo.moneda(factura.getTotal()) + "?", "Confirmar factura", JOptionPane.YES_NO_OPTION);
        if (opcion != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            Factura emitida = servidor.crearFactura(factura);
            File archivo = ExportadorFactura.exportar(emitida);
            vaciarFactura();
            cargarProductos();
            ofrecerAbrir(emitida, archivo);
        } catch (StockInsuficienteException e) {
            // HU-10: otro vendedor pudo vender el producto mientras se armaba esta factura
            Estilo.aviso(this, e.getMessage() + ".\nNo se emitió la factura. Las existencias se actualizaron: "
                    + "ajuste la cantidad e intente de nuevo.");
            cargarProductos();
        } catch (DatoInvalidoException | ProductoNoEncontradoException e) {
            Estilo.aviso(this, e.getMessage());
        } catch (IOException e) {
            Estilo.error(this, e.getMessage());
        }
    }

    private void ofrecerAbrir(Factura emitida, File archivo) {
        String mensaje = "Factura " + emitida.getNumeroFormateado() + " emitida por " + Estilo.moneda(emitida.getTotal())
                + ".\nArchivo guardado en:\n" + archivo.getAbsolutePath();
        if (!Desktop.isDesktopSupported()) {
            Estilo.exito(this, mensaje);
            return;
        }
        int opcion = JOptionPane.showOptionDialog(this, mensaje, "Factura emitida", JOptionPane.YES_NO_OPTION,
                JOptionPane.INFORMATION_MESSAGE, null, new String[]{"Abrir archivo", "Cerrar"}, "Abrir archivo");
        if (opcion == 0) {
            try {
                Desktop.getDesktop().open(archivo);
            } catch (IOException | UnsupportedOperationException e) {
                Estilo.error(this, "No se pudo abrir el archivo: " + e.getMessage());
            }
        }
    }

    private void vaciarFactura() {
        factura = null;
        comboClienteCambio();
    }

    private void actualizarDetalle() {
        modeloTabla.setRowCount(0);
        if (factura == null) {
            return;
        }
        for (LineaFactura l : factura.getLineas()) {
            modeloTabla.addRow(new Object[]{l.getCodigoProducto(), l.getNombreProducto(), l.getCantidad(),
                Estilo.moneda(l.getPrecioUnitario()), Formato.porcentaje(l.getTasaImpuesto()),
                Estilo.moneda(l.getSubtotal())});
        }
        valorSubtotal.setText(Estilo.moneda(factura.getSubtotal()));
        etiquetaDescuento.setText("Descuento (" + Formato.porcentaje(factura.getPorcentajeDescuento()) + ")");
        valorDescuento.setText("-" + Estilo.moneda(factura.getDescuento()));
        valorImpuesto.setText(Estilo.moneda(factura.getImpuesto()));
        valorTotal.setText(Estilo.moneda(factura.getTotal()));
        botonEmitir.setEnabled(!factura.estaVacia());
    }

    private JLabel montoTotales(boolean destacado) {
        JLabel etiqueta = new JLabel("₡0,00", JLabel.RIGHT);
        etiqueta.setFont(Estilo.fuente(Font.BOLD, destacado ? 20 : 15));
        etiqueta.setForeground(destacado ? Estilo.AZUL : Estilo.TEXTO);
        return etiqueta;
    }
}
