-- =====================================================================================
-- 03 · Datos iniciales: catálogo de eventos de ejemplo (ejecutar conectado a eftdb)
-- El servicio de eventos carga estos mismos datos al arrancar si la tabla está vacía.
-- =====================================================================================
INSERT INTO eventos (codigo, nombre, fecha, precio, entradas_disponibles) VALUES
  ('EVT-001', 'Concierto Rock Santiago',      '2027-01-15 20:00:00', 25000.00, 200),
  ('EVT-002', 'Festival de Jazz Valparaíso',  '2027-02-06 19:30:00', 18000.00, 150),
  ('EVT-003', 'Obra de Teatro: La Pérgola',   '2027-02-20 21:00:00', 12000.00,  80)
ON CONFLICT (codigo) DO NOTHING;
