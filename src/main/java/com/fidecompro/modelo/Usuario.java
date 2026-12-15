package com.fidecompro.modelo;

import java.util.Objects;

// Persona que puede ingresar al sistema. Cada rol define sus permisos (polimorfismo).
// Las credenciales se validan en el servidor contra la base de datos.
public abstract class Usuario extends Persona {

    private static final long serialVersionUID = 1L;

    private String nombreUsuario;
    // Solo viaja al servidor al crear el usuario; el servidor guarda el hash y
    // nunca devuelve la contrasena a los clientes (por eso puede ser null)
    private String contrasena;
    private boolean activo = true;

    public Usuario(String cedula, String nombre, String nombreUsuario, String contrasena) {
        super(cedula, nombre, "", "");
        this.nombreUsuario = nombreUsuario;
        this.contrasena = contrasena;
    }

    public abstract String getRol();

    public abstract boolean puedeGestionarUsuarios();

    public abstract boolean puedeGestionarInventario();

    // HU-12: el administrador ve todas las facturas; el vendedor solo las que emitio
    public abstract boolean puedeVerTodasLasFacturas();

    // Dos usuarios son el mismo si tienen el mismo nombre de usuario
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Usuario)) {
            return false;
        }
        return nombreUsuario.equalsIgnoreCase(((Usuario) o).nombreUsuario);
    }

    @Override
    public int hashCode() {
        return Objects.hash(nombreUsuario.toLowerCase());
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
