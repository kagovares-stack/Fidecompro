package com.fidecompro.modelo;

public class Vendedor extends Usuario {

    private static final long serialVersionUID = 1L;

    public Vendedor(String cedula, String nombre, String nombreUsuario, String contrasena) {
        super(cedula, nombre, nombreUsuario, contrasena);
    }

    @Override
    public String getRol() {
        return "Vendedor";
    }

    @Override
    public boolean puedeGestionarUsuarios() {
        return false;
    }

    @Override
    public boolean puedeGestionarInventario() {
        return false;
    }

    @Override
    public boolean puedeVerTodasLasFacturas() {
        return false;
    }
}
