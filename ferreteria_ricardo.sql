CREATE DATABASE IF NOT EXISTS ferreteria_ricardo;
USE ferreteria_ricardo;

CREATE TABLE IF NOT EXISTS perfiles (
    nombre VARCHAR(30) PRIMARY KEY,
    permisos_configurados BOOLEAN NOT NULL DEFAULT FALSE,
    version_permisos INT NOT NULL DEFAULT 0
);

INSERT IGNORE INTO perfiles (nombre) VALUES
('vendedor'), ('almacen'), ('logistico'), ('administrador');

CREATE TABLE IF NOT EXISTS usuarios (
    idusuario INT AUTO_INCREMENT PRIMARY KEY,
    dni VARCHAR(8) NOT NULL UNIQUE,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    usuario VARCHAR(40) NOT NULL UNIQUE,
    clave VARCHAR(200) NOT NULL,
    perfil VARCHAR(30) NOT NULL,
    estado VARCHAR(15) NOT NULL DEFAULT 'Activo',
    CONSTRAINT fk_usuarios_perfiles FOREIGN KEY (perfil) REFERENCES perfiles(nombre)
);

CREATE TABLE IF NOT EXISTS perfil_permisos (
    nombre VARCHAR(30) NOT NULL,
    modulo VARCHAR(40) NOT NULL,
    PRIMARY KEY (nombre, modulo),
    CONSTRAINT fk_perfil_permisos_perfil FOREIGN KEY (nombre) REFERENCES perfiles(nombre) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS clientes (
    idcliente INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    documento VARCHAR(11) NOT NULL UNIQUE,
    telefono VARCHAR(30),
    email VARCHAR(120),
    estado VARCHAR(15) NOT NULL DEFAULT 'Activo'
);

CREATE TABLE IF NOT EXISTS proveedores (
    idproveedor INT AUTO_INCREMENT PRIMARY KEY,
    razon_social VARCHAR(120) NOT NULL,
    ruc VARCHAR(11) NOT NULL UNIQUE,
    telefono VARCHAR(30),
    email VARCHAR(120),
    estado VARCHAR(15) NOT NULL DEFAULT 'Activo'
);

CREATE TABLE IF NOT EXISTS productos (
    idproducto INT AUTO_INCREMENT PRIMARY KEY,
    descripcion VARCHAR(100) NOT NULL,
    costo DOUBLE NOT NULL DEFAULT 0,
    precio DOUBLE NOT NULL DEFAULT 0,
    stock DOUBLE NOT NULL DEFAULT 0,
    estado VARCHAR(15) NOT NULL DEFAULT 'Activo'
);

CREATE TABLE IF NOT EXISTS pedidos (
    idpedido INT AUTO_INCREMENT PRIMARY KEY,
    cliente VARCHAR(100) NOT NULL,
    vendedor VARCHAR(100) NOT NULL,
    fecha DATETIME,
    estado VARCHAR(30),
    total DOUBLE NOT NULL DEFAULT 0,
    idcliente INT,
    idusuario_vendedor INT,
    codigo_operacion VARCHAR(36) UNIQUE,
    requiere_entrega BOOLEAN NOT NULL DEFAULT FALSE,
    direccion_entrega VARCHAR(200),
    telefono_entrega VARCHAR(30),
    repartidor VARCHAR(100),
    vehiculo_entrega VARCHAR(30),
    estado_entrega VARCHAR(30),
    CONSTRAINT fk_pedidos_clientes FOREIGN KEY (idcliente) REFERENCES clientes(idcliente),
    CONSTRAINT fk_pedidos_vendedores FOREIGN KEY (idusuario_vendedor) REFERENCES usuarios(idusuario)
);

CREATE TABLE IF NOT EXISTS pagos (
    idpago INT AUTO_INCREMENT PRIMARY KEY,
    idpedido INT NOT NULL UNIQUE,
    metodo_pago VARCHAR(30) NOT NULL,
    importe DOUBLE NOT NULL,
    fecha_pago DATETIME NOT NULL,
    usuario_caja VARCHAR(100) NOT NULL,
    CONSTRAINT fk_pagos_pedidos FOREIGN KEY (idpedido) REFERENCES pedidos(idpedido)
);

CREATE TABLE IF NOT EXISTS pedido_detalles (
    iddetalle INT AUTO_INCREMENT PRIMARY KEY,
    cantidad INT NOT NULL,
    precio DOUBLE NOT NULL,
    subtotal DOUBLE NOT NULL,
    idpedido INT,
    idproducto INT,
    CONSTRAINT fk_pedido_detalles_pedidos FOREIGN KEY (idpedido) REFERENCES pedidos(idpedido),
    CONSTRAINT fk_pedido_detalles_productos FOREIGN KEY (idproducto) REFERENCES productos(idproducto)
);

CREATE TABLE IF NOT EXISTS facturas_compra (
    idfactura INT AUTO_INCREMENT PRIMARY KEY,
    numero_factura VARCHAR(30),
    proveedor VARCHAR(100),
    ruc_proveedor VARCHAR(20),
    fecha_factura DATE,
    fecha DATETIME,
    total DOUBLE NOT NULL DEFAULT 0,
    idproveedor INT,
    CONSTRAINT fk_facturas_proveedores FOREIGN KEY (idproveedor) REFERENCES proveedores(idproveedor)
);

CREATE TABLE IF NOT EXISTS factura_compra_detalles (
    iddetalle INT AUTO_INCREMENT PRIMARY KEY,
    cantidad INT NOT NULL,
    precio DOUBLE NOT NULL,
    subtotal DOUBLE NOT NULL,
    idfactura INT,
    idproducto INT,
    CONSTRAINT fk_factura_detalles_facturas FOREIGN KEY (idfactura) REFERENCES facturas_compra(idfactura),
    CONSTRAINT fk_factura_detalles_productos FOREIGN KEY (idproducto) REFERENCES productos(idproducto)
);

CREATE TABLE IF NOT EXISTS kardex (
    idkardex INT AUTO_INCREMENT PRIMARY KEY,
    fecha DATETIME,
    tipo VARCHAR(20),
    cantidad DOUBLE NOT NULL,
    stock_actual DOUBLE NOT NULL,
    descripcion VARCHAR(400),
    idproducto INT,
    CONSTRAINT fk_kardex_productos FOREIGN KEY (idproducto) REFERENCES productos(idproducto)
);
