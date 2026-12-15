-- =============================================================
-- Fidecompro - Esquema de la base de datos (Java DB / Apache Derby)
-- El servidor ejecuta este archivo la primera vez que arranca,
-- cuando la base de datos todavia no tiene tablas.
-- Cada sentencia termina en punto y coma.
-- =============================================================

-- Usuarios que pueden ingresar al sistema.
-- La contrasena se guarda como hash SHA-256, nunca en texto plano.
CREATE TABLE usuario (
    nombre_usuario  VARCHAR(30)  NOT NULL,
    cedula          VARCHAR(20)  NOT NULL,
    nombre          VARCHAR(100) NOT NULL,
    contrasena_hash CHAR(64)     NOT NULL,
    rol             VARCHAR(15)  NOT NULL,
    activo          BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_usuario PRIMARY KEY (nombre_usuario),
    CONSTRAINT ck_usuario_rol CHECK (rol IN ('ADMINISTRADOR', 'VENDEDOR'))
);

CREATE TABLE cliente (
    cedula       VARCHAR(20)  NOT NULL,
    nombre       VARCHAR(120) NOT NULL,
    correo       VARCHAR(100) NOT NULL,
    telefono     VARCHAR(20)  NOT NULL,
    direccion    VARCHAR(200) NOT NULL,
    tipo_cliente VARCHAR(12)  NOT NULL,
    CONSTRAINT pk_cliente PRIMARY KEY (cedula),
    CONSTRAINT ck_cliente_tipo CHECK (tipo_cliente IN ('MAYORISTA', 'DETALLISTA'))
);

-- Herencia Producto -> Alimenticio / Limpieza / Electronico:
-- una tabla padre con los datos comunes y una tabla por subclase
-- con sus datos propios, unidas por el codigo (relacion 1 a 1).
CREATE TABLE producto (
    codigo       VARCHAR(15)   NOT NULL,
    tipo         VARCHAR(12)   NOT NULL,
    nombre       VARCHAR(120)  NOT NULL,
    precio       DECIMAL(12,2) NOT NULL,
    stock        INT           NOT NULL,
    stock_minimo INT           NOT NULL,
    CONSTRAINT pk_producto PRIMARY KEY (codigo),
    CONSTRAINT ck_producto_tipo CHECK (tipo IN ('ALIMENTICIO', 'LIMPIEZA', 'ELECTRONICO')),
    CONSTRAINT ck_producto_precio CHECK (precio > 0),
    -- La base de datos tampoco permite existencias negativas
    CONSTRAINT ck_producto_stock CHECK (stock >= 0),
    CONSTRAINT ck_producto_minimo CHECK (stock_minimo >= 0)
);

CREATE TABLE producto_alimenticio (
    codigo            VARCHAR(15) NOT NULL,
    fecha_vencimiento DATE        NOT NULL,
    canasta_basica    BOOLEAN     NOT NULL,
    CONSTRAINT pk_producto_alimenticio PRIMARY KEY (codigo),
    CONSTRAINT fk_alimenticio_producto FOREIGN KEY (codigo) REFERENCES producto (codigo)
);

CREATE TABLE producto_limpieza (
    codigo       VARCHAR(15) NOT NULL,
    presentacion VARCHAR(30) NOT NULL,
    es_toxico    BOOLEAN     NOT NULL,
    CONSTRAINT pk_producto_limpieza PRIMARY KEY (codigo),
    CONSTRAINT fk_limpieza_producto FOREIGN KEY (codigo) REFERENCES producto (codigo)
);

CREATE TABLE producto_electronico (
    codigo         VARCHAR(15) NOT NULL,
    marca          VARCHAR(50) NOT NULL,
    garantia_meses INT         NOT NULL,
    CONSTRAINT pk_producto_electronico PRIMARY KEY (codigo),
    CONSTRAINT fk_electronico_producto FOREIGN KEY (codigo) REFERENCES producto (codigo),
    CONSTRAINT ck_electronico_garantia CHECK (garantia_meses >= 0)
);

-- Encabezado de la factura. Los totales se guardan para poder hacer
-- consultas rapidas (por ejemplo, lo vendido en el dia).
-- El porcentaje de descuento se copia del tipo de cliente al facturar,
-- asi la factura no cambia si despues el cliente cambia de tipo.
CREATE TABLE factura (
    numero               INT GENERATED ALWAYS AS IDENTITY (START WITH 1, INCREMENT BY 1),
    fecha                TIMESTAMP     NOT NULL,
    cedula_cliente       VARCHAR(20)   NOT NULL,
    nombre_usuario       VARCHAR(30)   NOT NULL,
    porcentaje_descuento DECIMAL(5,4)  NOT NULL,
    subtotal             DECIMAL(14,2) NOT NULL,
    descuento            DECIMAL(14,2) NOT NULL,
    impuesto             DECIMAL(14,2) NOT NULL,
    total                DECIMAL(14,2) NOT NULL,
    CONSTRAINT pk_factura PRIMARY KEY (numero),
    CONSTRAINT fk_factura_cliente FOREIGN KEY (cedula_cliente) REFERENCES cliente (cedula),
    CONSTRAINT fk_factura_usuario FOREIGN KEY (nombre_usuario) REFERENCES usuario (nombre_usuario)
);

-- Lineas de la factura. Nombre, precio e IVA se copian del producto al
-- momento de facturar: si el precio cambia despues, la factura se mantiene igual.
CREATE TABLE detalle_factura (
    numero_factura  INT           NOT NULL,
    linea           INT           NOT NULL,
    codigo_producto VARCHAR(15)   NOT NULL,
    nombre_producto VARCHAR(120)  NOT NULL,
    cantidad        INT           NOT NULL,
    precio_unitario DECIMAL(12,2) NOT NULL,
    tasa_impuesto   DECIMAL(5,4)  NOT NULL,
    CONSTRAINT pk_detalle_factura PRIMARY KEY (numero_factura, linea),
    CONSTRAINT fk_detalle_factura FOREIGN KEY (numero_factura) REFERENCES factura (numero),
    CONSTRAINT fk_detalle_producto FOREIGN KEY (codigo_producto) REFERENCES producto (codigo),
    CONSTRAINT ck_detalle_cantidad CHECK (cantidad > 0)
);

CREATE INDEX ix_factura_fecha ON factura (fecha);
CREATE INDEX ix_factura_usuario ON factura (nombre_usuario);
