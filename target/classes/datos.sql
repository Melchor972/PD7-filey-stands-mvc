-- Datos de ejemplo. Las fechas son relativas a hoy (sintaxis de H2) para que
-- las notificaciones siempre tengan casos que mostrar.

INSERT INTO editorial VALUES ('E-001', 'Editorial Gaceta',     'contacto@gaceta.com');
INSERT INTO editorial VALUES ('E-002', 'Letras Libres',        'contacto@letraslibres.com');
INSERT INTO editorial VALUES ('E-003', 'Fondo Peninsular',     'ventas@fondopeninsular.com');

INSERT INTO stand VALUES ('S-01', '3x3', 9.0,  4500.0,  'RESERVADO');
INSERT INTO stand VALUES ('S-02', '4x4', 16.0, 8000.0,  'OCUPADO');
INSERT INTO stand VALUES ('S-03', '3x3', 9.0,  4500.0,  'DISPONIBLE');
INSERT INTO stand VALUES ('S-04', '4x5', 20.0, 10000.0, 'BLOQUEADO');
INSERT INTO stand VALUES ('S-05', '3x4', 12.0, 6000.0,  'RESERVADO');

-- (id, stand, editorial, fecha, vigencia, costo_total, fecha_limite_pago)
INSERT INTO reservacion VALUES (1, 'S-01', 'E-001', CURRENT_DATE, DATEADD('DAY', 1, CURRENT_DATE), 4500.0, DATEADD('DAY', 2, CURRENT_DATE));
INSERT INTO reservacion VALUES (2, 'S-02', 'E-002', DATEADD('DAY', -10, CURRENT_DATE), NULL, 8000.0, DATEADD('DAY', 20, CURRENT_DATE));
INSERT INTO reservacion VALUES (3, 'S-05', 'E-003', CURRENT_DATE, DATEADD('DAY', 10, CURRENT_DATE), 6000.0, DATEADD('DAY', 30, CURRENT_DATE));

-- (id, reservacion, fecha_pago, monto)  -> la reservacion 2 lleva 4800 de 8000 (60%)
INSERT INTO pago VALUES (1, 2, DATEADD('DAY', -10, CURRENT_DATE), 3000.0);
INSERT INTO pago VALUES (2, 2, DATEADD('DAY', -3, CURRENT_DATE), 1800.0);
INSERT INTO pago VALUES (3, 3, CURRENT_DATE, 1000.0);
