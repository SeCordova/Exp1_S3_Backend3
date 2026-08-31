-- Tablas de negocio del Banco XYZ (datos migrados desde el legacy)
-- Compatible con H2 y MySQL

CREATE TABLE IF NOT EXISTS transacciones (
    id BIGINT,
    fecha VARCHAR(10),
    monto DOUBLE,
    tipo VARCHAR(20),
    anomalia BOOLEAN
);

CREATE TABLE IF NOT EXISTS cuentas (
    cuenta_id BIGINT,
    nombre VARCHAR(100),
    saldo DOUBLE,
    edad INT,
    tipo VARCHAR(20),
    saldo_final DOUBLE
);

CREATE TABLE IF NOT EXISTS operaciones_anuales (
    cuenta_id BIGINT,
    fecha VARCHAR(10),
    transaccion VARCHAR(20),
    monto DOUBLE,
    descripcion VARCHAR(100)
);
