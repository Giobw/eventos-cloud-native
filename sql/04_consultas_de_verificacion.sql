-- =====================================================================================
-- 04 · Consultas para verificar (evidencia del informe y del video)
-- =====================================================================================
SELECT id, codigo, nombre, fecha, precio, entradas_disponibles FROM eventos ORDER BY id;
SELECT id, evento_codigo, cantidad, precio_unitario, total, user_id, created_at FROM compras ORDER BY id DESC;
SELECT id, event_id, user_id, seat, status, s3_key, uploaded_to_s3 FROM tickets ORDER BY id DESC;
-- Mensajes que el consumidor sacó de la cola 1 de RabbitMQ y guardó en la base:
SELECT id, message_id, tipo, compra_id, ticket_id, event_id, user_id, saved_at FROM mensajes_cola ORDER BY id DESC;
