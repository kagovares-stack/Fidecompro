package com.fidecompro.red;

import java.io.IOException;
import java.io.Serializable;

// Mensaje que el servidor devuelve. Si la operacion falla, la excepcion viaja
// serializada dentro de la respuesta y el cliente la vuelve a lanzar con su tipo original
// (por ejemplo StockInsuficienteException), asi las ventanas la manejan igual que antes.
public class Respuesta implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Serializable dato;
    private final Exception error;

    private Respuesta(Serializable dato, Exception error) {
        this.dato = dato;
        this.error = error;
    }

    public static Respuesta ok(Serializable dato) {
        return new Respuesta(dato, null);
    }

    public static Respuesta ok() {
        return new Respuesta(null, null);
    }

    public static Respuesta error(Exception error) {
        return new Respuesta(null, error);
    }

    public boolean isExitosa() {
        return error == null;
    }

    public Exception getError() {
        return error;
    }

    // Si el error es del tipo indicado lo lanza; si no, deja seguir la revision
    public <E extends Exception> Respuesta siFallo(Class<E> tipo) throws E {
        if (tipo.isInstance(error)) {
            throw tipo.cast(error);
        }
        return this;
    }

    // Devuelve el dato. Cualquier error que no se reviso con siFallo llega como IOException.
    @SuppressWarnings("unchecked")
    public <T> T getDato() throws IOException {
        if (error != null) {
            throw new IOException(error.getMessage(), error);
        }
        return (T) dato;
    }
}
