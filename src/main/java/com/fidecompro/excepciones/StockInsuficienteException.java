package com.fidecompro.excepciones;

public class StockInsuficienteException extends Exception {

    private static final long serialVersionUID = 1L;

    public StockInsuficienteException(String producto, int disponible) {
        super("Stock insuficiente de " + producto + ": quedan " + disponible + " unidades");
    }
}
