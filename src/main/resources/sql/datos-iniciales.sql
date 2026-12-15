-- =============================================================
-- Fidecompro - Datos de ejemplo para probar la aplicacion
-- Se cargan una sola vez, justo despues de crear el esquema.
-- =============================================================

-- Contrasenas: admin -> admin123, jmora -> vende123 (guardadas como SHA-256)
INSERT INTO usuario (nombre_usuario, cedula, nombre, contrasena_hash, rol, activo) VALUES
    ('admin', '1-1111-1111', 'María Rojas', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMINISTRADOR', TRUE),
    ('jmora', '1-0987-0654', 'José Mora', '1ad6411c0c7d03159718fe5db7230462688551a309af849b5e03edfc6650b030', 'VENDEDOR', TRUE);

INSERT INTO cliente (cedula, nombre, correo, telefono, direccion, tipo_cliente) VALUES
    ('1-1234-0567', 'Ana Castro Vargas', 'ana.castro@correo.cr', '8812-4450', 'San José, Curridabat', 'DETALLISTA'),
    ('3-101-458963', 'Distribuidora La Esquina S.A.', 'compras@laesquina.cr', '2245-8812', 'Heredia, San Pablo, 200 m norte de la iglesia', 'MAYORISTA'),
    ('3-101-702114', 'Minisúper El Roble', 'elroble@correo.cr', '2440-1187', 'Alajuela, El Roble', 'MAYORISTA'),
    ('2-0789-0312', 'Pedro Solís Mora', 'psolis@correo.cr', '7015-9932', 'Alajuela, Grecia', 'DETALLISTA'),
    ('3-101-655870', 'Pulpería Doña Rosa', 'donarosa@correo.cr', '2556-0041', 'Cartago, Paraíso', 'MAYORISTA');

INSERT INTO producto (codigo, tipo, nombre, precio, stock, stock_minimo) VALUES
    ('A-1001', 'ALIMENTICIO', 'Arroz Tío Pelón 2 kg', 2150, 340, 100),
    ('A-1014', 'ALIMENTICIO', 'Aceite Clover 1 L', 1980, 11, 30),
    ('L-2005', 'LIMPIEZA', 'Cloro Irex 3.8 L', 1890, 6, 20),
    ('L-2011', 'LIMPIEZA', 'Jabón en polvo Xedex 5 kg', 7650, 58, 15),
    ('E-3002', 'ELECTRONICO', 'Licuadora Oster 600 W', 32500, 4, 5),
    ('E-3010', 'ELECTRONICO', 'Arrocera Black+Decker 1.2 L', 18900, 22, 5);

INSERT INTO producto_alimenticio (codigo, fecha_vencimiento, canasta_basica) VALUES
    ('A-1001', '2027-06-30', TRUE),
    ('A-1014', '2027-03-15', TRUE);

INSERT INTO producto_limpieza (codigo, presentacion, es_toxico) VALUES
    ('L-2005', '3.8 L', TRUE),
    ('L-2011', '5 kg', FALSE);

INSERT INTO producto_electronico (codigo, marca, garantia_meses) VALUES
    ('E-3002', 'Oster', 12),
    ('E-3010', 'Black+Decker', 6);
