# Fidecompro

Proyecto final del curso Programación Cliente/Servidor Concurrente, hecho por Kristel Amanda Garcia Ovares.

Es una aplicación de escritorio en Java Swing para Fidecompro, una cadena de venta al por mayor. Permite facturar a los clientes y llevar el control del inventario. Para la entrega final la aplicación quedó dividida en un servidor y uno o varios clientes que se comunican por la red con sockets, y toda la información se guarda en una base de datos Java DB.


## Cómo correrlo

1. Abrir la carpeta del proyecto en NetBeans (File > Open Project).
2. **Primero el servidor**: clic derecho sobre el proyecto > Run Maven > **Ejecutar servidor** (o Run File sobre `com.fidecompro.servidor.MainServidor`). Se abre la ventana del servidor. La primera vez crea la base de datos en la carpeta `basedatos-fidecompro` con las tablas y los datos de ejemplo.
3. **Después el cliente**: Run (F6). La clase principal es `com.fidecompro.Main`. Se puede correr varias veces para tener varios vendedores conectados al mismo tiempo.

En el inicio de sesión se escribe la dirección del servidor: `localhost` si está en la misma computadora, o la IP que muestra la ventana del servidor si el cliente está en otra computadora de la misma red. El puerto es el 5070.

Usuarios de prueba:

| Usuario | Contraseña | Rol |
|---|---|---|
| admin | admin123 | Administrador |
| jmora | vende123 | Vendedor |

No hay que instalar nada aparte: Java DB (Apache Derby) viene como dependencia de Maven y corre embebida dentro del servidor.


## Cómo está organizado

```
cliente (Swing)                           servidor
VentanaLogin, VentanaFactura...           VentanaServidor
        |                                       |
ConexionServidor  -- socket TCP 5070 -->  ServidorFidecompro (acepta conexiones)
  Peticion / Respuesta serializadas             |
                                          HiloCliente (un hilo por cliente)
                                                |
                                          DAOs (UsuarioDAO, ClienteDAO, ProductoDAO, FacturaDAO)
                                                |
                                          Java DB "basedatos-fidecompro"
```

El código está dividido en estos paquetes:

- **modelo**: las clases del dominio. `Persona` es la clase padre de `Usuario` (que a su vez es padre de `Administrador` y `Vendedor`) y de `Cliente`. `Producto` es abstracta y tiene tres tipos: `ProductoAlimenticio`, `ProductoLimpieza` y `ProductoElectronico`, cada uno con su propio IVA (polimorfismo). Para la entrega final se agregaron `Factura` y `LineaFactura`.
- **excepciones**: las excepciones propias. Como son serializables, cuando el servidor rechaza algo la excepción viaja por el socket y el cliente la vuelve a lanzar con su tipo original.
- **red**: lo que comparten cliente y servidor: la lista de acciones (`Accion`), los mensajes `Peticion` y `Respuesta` y el puerto.
- **servidor**: `ServidorFidecompro` escucha en el puerto y atiende a cada cliente en su propio hilo (`HiloCliente`) con un pool de hilos. La ventana muestra las IP, los clientes conectados y un registro de cada petición.
- **datos**: la conexión a Java DB (`ConexionBD`) y un DAO por tabla. El esquema y los datos de ejemplo están en `src/main/resources/sql`.
- **cliente**: `ConexionServidor`, que mantiene el socket abierto durante la sesión y tiene un método por cada operación, y `ExportadorFactura`, que genera el archivo de la factura.
- **hilos**: el monitor de inventario, que corre en segundo plano y le pregunta al servidor cada 30 segundos cuáles productos están bajo el mínimo.
- **vista**: todas las ventanas hechas con Swing.


## Base de datos

| Tabla | Para qué sirve |
|---|---|
| usuario | usuarios del sistema; la contraseña se guarda como hash SHA-256 |
| cliente | clientes, con su tipo (mayorista 5 % de descuento, detallista 0 %) |
| producto | datos comunes de todos los productos |
| producto_alimenticio, producto_limpieza, producto_electronico | datos propios de cada tipo (herencia: una tabla por subclase) |
| factura | encabezado de cada factura con sus totales |
| detalle_factura | líneas de cada factura, con una copia del precio y el IVA del momento |


## Historias de usuario

| HU | Descripción | Dónde |
|---|---|---|
| HU-01 | Iniciar sesión con usuario y contraseña | VentanaLogin, UsuarioDAO.autenticar |
| HU-02 | Cerrar sesión | VentanaMenuPrincipal |
| HU-03 | El administrador crea y desactiva usuarios | VentanaUsuarios |
| HU-04 | Registrar clientes | VentanaClientes |
| HU-05 | Buscar y editar clientes | VentanaClientes |
| HU-06 | Registrar productos según su tipo | VentanaProductos |
| HU-07 | Entradas de mercadería y cambios de precio | VentanaProductos |
| HU-08 | Alerta automática de stock bajo (hilo) | HiloMonitorInventario |
| HU-09 | Crear la factura de un cliente | VentanaFactura, FacturaDAO.registrar |
| HU-10 | Validar que haya existencias al facturar | VentanaFactura y ProductoDAO.descontarStock |
| HU-11 | Exportar la factura a un archivo | ExportadorFactura (carpeta `facturas`) |
| HU-12 | Historial de facturas | VentanaHistorial |


## Decisiones importantes

- **El servidor no confía en el cliente.** El vendedor de la factura es el usuario de la sesión, y los precios e impuestos se vuelven a leer de la base de datos al emitir la factura. Los permisos de cada rol también se revisan en el servidor.
- **Dos vendedores vendiendo lo mismo al mismo tiempo.** El stock se rebaja con `UPDATE producto SET stock = stock - ? WHERE codigo = ? AND stock >= ?`. La base de datos bloquea la fila, así que el stock nunca queda negativo. Toda la factura es una transacción: si un producto no alcanza, se hace rollback y no queda nada a medias. Lo probé con 10 clientes comprando al mismo tiempo las 4 licuadoras que había: se emitieron 4 facturas y las otras 6 recibieron el aviso de stock insuficiente.
- **Las facturas no cambian después.** Cada línea guarda el nombre, el precio y el IVA del producto, y la factura guarda el descuento del cliente en ese momento.


## Cambios desde el avance 2

En el avance 2 los datos se guardaban en archivos `.dat` con serialización y todo corría en un solo programa. Para la entrega final:

- Se agregó la parte de red: servidor multihilo con sockets y un cliente que se conecta a él.
- Los archivos `.dat` se reemplazaron por la base de datos Java DB (las clases `ListaUsuarios`, `ListaClientes`, `Inventario` y `GestorArchivos` pasaron a ser los DAO). La serialización ahora se usa para enviar los objetos por el socket.
- Las contraseñas se guardan con hash en vez de texto plano.
- Se terminaron las historias HU-09 a HU-12 (facturación e historial).
- El monitor de stock bajo ahora consulta al servidor, así el administrador ve también lo que venden los demás vendedores.
