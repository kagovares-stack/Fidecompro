package com.fidecompro.excepciones;

// El servidor la lanza cuando un usuario pide algo que su rol no permite
// (por ejemplo, un vendedor que intenta crear usuarios) o si no ha iniciado sesion
public class AccesoDenegadoException extends Exception {

    private static final long serialVersionUID = 1L;

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
