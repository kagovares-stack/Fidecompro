package com.fidecompro.excepciones;

public class ProductoNoEncontradoException extends Exception {

    private static final long serialVersionUID = 1L;

    public ProductoNoEncontradoException(String codigo) {
        super("Producto no encontrado: " + codigo);
    }
}
