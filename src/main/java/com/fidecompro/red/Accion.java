package com.fidecompro.red;

// Operaciones que el cliente le puede pedir al servidor.
// Entre parentesis: los datos que viajan en la peticion y lo que se devuelve.
public enum Accion {

    // Sesion
    INICIAR_SESION,         // (usuario, contrasena) -> Usuario
    CERRAR_SESION,          // () -> nada; el servidor cierra la conexion

    // HU-03 usuarios (solo administrador)
    LISTAR_USUARIOS,        // () -> ArrayList<Usuario>
    CREAR_USUARIO,          // (Usuario) -> nada
    CAMBIAR_ESTADO_USUARIO, // (nombreUsuario, Boolean activo) -> nada

    // HU-04 y HU-05 clientes
    BUSCAR_CLIENTES,        // (texto) -> ArrayList<Cliente>
    AGREGAR_CLIENTE,        // (Cliente) -> nada
    ACTUALIZAR_CLIENTE,     // (Cliente) -> nada

    // HU-06, HU-07 y HU-08 productos e inventario
    LISTAR_PRODUCTOS,       // () -> ArrayList<Producto>
    AGREGAR_PRODUCTO,       // (Producto) -> nada (solo administrador)
    REGISTRAR_ENTRADA,      // (codigo, Integer cantidad) -> Producto actualizado (solo administrador)
    CAMBIAR_PRECIO,         // (codigo, Double precio) -> nada (solo administrador)
    LISTAR_STOCK_BAJO,      // () -> ArrayList<Producto>

    // HU-09 a HU-12 facturacion
    CREAR_FACTURA,          // (Factura borrador) -> Factura emitida con numero y fecha
    LISTAR_FACTURAS,        // (texto) -> ArrayList<Factura>

    // Indicadores del menu principal
    RESUMEN                 // () -> Resumen
}
