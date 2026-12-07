-- Datos de ejemplo para desarrollo.
-- Usuarios de prueba (contraseñas cifradas con BCrypt):
--   admin   / Admin123!    -> rol ADMIN
--   usuario / Usuario123!  -> rol USER

INSERT INTO usuarios (username, email, password_hash, rol) VALUES
('admin',   'admin@inventario.local',   '$2a$10$BPGt0W1eEJev8q0w6y5C4O.n5VaI/rPXdJJQiYhVtK46Q3aYv3DKu', 'ADMIN'),
('usuario', 'usuario@inventario.local', '$2a$10$gevk.v/GLpLNowv298n15.kkvADaPmIRn4l1R5fdVsO6ErZWyv8D.', 'USER');

INSERT INTO categorias (nombre) VALUES
('Informática'),
('Periféricos'),
('Redes'),
('Material de oficina'),
('Mobiliario');

INSERT INTO productos (sku, nombre, descripcion, precio, stock, stock_minimo, categoria_id) VALUES
('INF-0001', 'Portátil 14" i5 16GB',        'Portátil corporativo con SSD de 512 GB',      749.90, 12,  5, 1),
('INF-0002', 'Monitor 27" QHD',              'Monitor IPS 2560x1440 con altavoces',         229.00, 20,  5, 1),
('INF-0003', 'Disco SSD externo 1TB',        'USB-C 3.2, 1050 MB/s',                         89.95,  3,  5, 1),
('PER-0001', 'Teclado mecánico ES',          'Distribución española, switches marrones',      59.90, 35, 10, 2),
('PER-0002', 'Ratón inalámbrico ergonómico', 'Receptor USB y Bluetooth',                      34.50, 40, 10, 2),
('PER-0003', 'Webcam Full HD',               'Con micrófono y tapa de privacidad',            45.00,  4,  5, 2),
('PER-0004', 'Auriculares con micrófono',    'Cancelación de ruido, USB-A',                   39.99, 18,  8, 2),
('RED-0001', 'Switch 24 puertos Gigabit',    'Gestionable, montaje en rack',                 189.00,  6,  2, 3),
('RED-0002', 'Punto de acceso Wi-Fi 6',      'PoE, gestión en la nube',                      129.00,  2,  3, 3),
('RED-0003', 'Cable Cat6 3m',                'Latiguillo RJ45 azul',                           3.20, 150, 50, 3),
('OFI-0001', 'Paquete folios A4 500 hojas',  '80 g/m²',                                        4.75, 200, 40, 4),
('OFI-0002', 'Bolígrafos azules (caja 50)',  'Punta media',                                    9.90,  25, 10, 4),
('OFI-0003', 'Archivador de palanca',        'Lomo ancho, A4',                                 2.95,   8, 15, 4),
('MOB-0001', 'Silla ergonómica',             'Respaldo de malla y soporte lumbar',           199.00,  7,  3, 5),
('MOB-0002', 'Mesa elevable eléctrica',      '140x70 cm, memoria de altura',                 389.00,  1,  2, 5);

INSERT INTO movimientos_stock (producto_id, usuario_id, tipo, cantidad, motivo) VALUES
(1,  1, 'ENTRADA', 12, 'Stock inicial'),
(4,  1, 'ENTRADA', 40, 'Pedido proveedor PRV-2201'),
(4,  2, 'SALIDA',   5, 'Entrega a departamento de Soporte'),
(10, 2, 'SALIDA',  20, 'Instalación planta 2'),
(13, 1, 'AJUSTE',   8, 'Recuento trimestral');
