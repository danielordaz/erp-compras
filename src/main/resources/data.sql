-- ============================================================
-- Datos semilla del módulo de Compras (paquete A)
-- ============================================================
-- Este script se ejecuta en cada arranque de la aplicación.
-- INSERT IGNORE evita duplicados si los datos ya existen.
--
-- Reglas acordadas con el paquete B (reposición):
--   * Proveedores del enunciado: IDs 1, 2 y 3.
--   * Datos adicionales: a partir del ID 100.
--   * Distrinfo Castilla (1) es el proveedor preferente de los productos 1-4.
--   * Papelería Central Norte (2) es el proveedor preferente de los productos 5-6.
--   * TecnoImport Iberia (3) es una alternativa para los productos 1-4.
--   * Si un producto no tuviera preferente, la propuesta de reposición debe
--     elegir el proveedor activo con menor precio de compra.

INSERT IGNORE INTO proveedor
    (id, cif, razon_social, email, telefono, direccion, condiciones_pago, activo)
VALUES
    (1, 'B12345678', 'Distrinfo Castilla', 'compras@distrinfo.example', '983123456',
     'Calle Mayor 10, Valladolid', '30 días', 1),
    (2, 'B87654321', 'Papelería Central Norte', 'pedidos@papelerianorte.example', '984222333',
     'Avenida de la Constitución 25, Oviedo', '60 días', 1),
    (3, 'B11223344', 'TecnoImport Iberia', 'ventas@tecnoimport.example', '915555666',
     'Calle Tecnología 8, Madrid', '45 días', 1),
    -- Proveedor de ejemplo para el estado Inactivo; no participa en reposición.
    (100, 'B99887766', 'Suministros del Norte', 'admin@suministrosnorte.example', '942111222',
     'Polígono Industrial 4, Santander', '30 días', 0);

INSERT IGNORE INTO producto_proveedor
    (id, proveedor_id, producto_id, referencia_proveedor, precio_compra, plazo_entrega_dias, preferente)
VALUES
    -- Distrinfo Castilla: productos 1-4, preferente en todos ellos.
    (1, 1, 1, 'PORT-001-DI', 620.00, 7, 1),
    (2, 1, 2, 'MON-024-DI', 110.50, 5, 1),
    (3, 1, 3, 'TEC-010-DI', 18.75, 4, 1),
    (4, 1, 4, 'RAT-005-DI', 12.30, 2, 1),
    -- Papelería Central Norte: productos 5-6, preferente en ambos.
    (5, 2, 5, 'PAP-A4-PC', 4.20, 3, 1),
    (6, 2, 6, 'TON-HP-PC', 48.90, 4, 1),
    -- TecnoImport Iberia: alternativa para productos 1-4 (no preferente).
    (7, 3, 1, 'PORT-001-TI', 610.00, 6, 0),
    (8, 3, 2, 'MON-024-TI', 109.00, 5, 0),
    (9, 3, 3, 'TEC-010-TI', 18.00, 3, 0),
    (10, 3, 4, 'RAT-005-TI', 12.00, 2, 0);
