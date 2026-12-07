-- Recibos y cuotas de ejemplo consultables por DNI (70000000) o código de suministro
INSERT INTO service_bills (id, wallet_phone, company_name, service_category, supply_number, amount, due_date, paid) VALUES
    ('c1111111-1111-1111-1111-111111111111', '999888777', 'Banco Ripley', 'Tarjeta Soles', '70000000', 185.40, '2026-12-16', false),
    ('c2222222-2222-2222-2222-222222222222', '999888777', 'Banco Ripley', 'Préstamo Soles', '70000000', 240.00, '2026-12-22', false),
    ('c3333333-3333-3333-3333-333333333333', '999888777', 'Banco Ripley', 'SuperEfectivo', '70000000', 130.50, '2026-12-28', false),
    ('c4444444-4444-4444-4444-444444444444', '999888777', 'Luz del Sur', 'Recibo de Luz', '70000000', 92.80, '2026-12-14', false),
    ('c5555555-5555-5555-5555-555555555555', '999888777', 'Movistar Fibra', 'Internet Hogar', '70000000', 109.90, '2026-12-19', false),
    ('c6666666-6666-6666-6666-666666666666', '999888777', 'Sedapal', 'Servicio de Agua', '70000000', 46.20, '2026-12-21', false),
    ('c7777777-7777-7777-7777-777777777777', '999888777', 'Claro', 'Plan Postpago', '70000000', 59.90, '2026-12-17', false);
