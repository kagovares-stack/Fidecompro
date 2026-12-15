package com.fidecompro.red;

import java.io.Serializable;

// Mensaje que el cliente envia al servidor por el socket (se serializa con ObjectOutputStream)
public class Peticion implements Serializable {

    private static final long serialVersionUID = 1L;

    private final Accion accion;
    private final Serializable[] datos;

    public Peticion(Accion accion, Serializable... datos) {
        this.accion = accion;
        this.datos = datos;
    }

    public Accion getAccion() {
        return accion;
    }

    // Devuelve el dato en la posicion indicada con el tipo esperado.
    // Si falta o es de otro tipo la peticion esta mal formada.
    public <T> T getDato(int posicion, Class<T> tipo) {
        if (posicion >= datos.length || !tipo.isInstance(datos[posicion])) {
            throw new IllegalArgumentException("La petición " + accion + " no trae el dato " + (posicion + 1)
                    + " de tipo " + tipo.getSimpleName());
        }
        return tipo.cast(datos[posicion]);
    }

    public String getTexto(int posicion) {
        return getDato(posicion, String.class);
    }
}
