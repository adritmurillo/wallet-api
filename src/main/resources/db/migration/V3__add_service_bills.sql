CREATE TABLE service_bills (
                               id UUID PRIMARY KEY,
                               wallet_phone VARCHAR(20) NOT NULL,
                               company_name VARCHAR(80) NOT NULL,
                               service_category VARCHAR(40) NOT NULL,
                               supply_number VARCHAR(40) NOT NULL,
                               amount NUMERIC(15, 2) NOT NULL CHECK (amount >= 1.00),
                               due_date DATE NOT NULL,
                               paid BOOLEAN NOT NULL DEFAULT FALSE,
                               paid_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_service_bills_phone_paid ON service_bills (wallet_phone, paid);

INSERT INTO service_bills (id, wallet_phone, company_name, service_category, supply_number, amount, due_date,
                           paid) VALUES
                                     ('a1111111-1111-1111-1111-111111111111', '999888777', 'Luz del Sur', 'ELECTRICIDAD', 'SUM-849201', 85.50,
                                      '2026-12-15', false),
                                     ('a2222222-2222-2222-2222-222222222222', '999888777', 'Movistar Fibra', 'INTERNET', 'CLI-902144', 119.90,
                                      '2026-12-10', false),
                                     ('a3333333-3333-3333-3333-333333333333', '999888777', 'Sedapal', 'AGUA', 'NIS-330192', 42.30, '2026-12-20',
                                      false),
                                     ('a4444444-4444-4444-4444-444444444444', '999888777', 'Netflix Premium', 'STREAMING', 'NF-774810', 44.90,
                                      '2026-12-05', false),
                                     ('b1111111-1111-1111-1111-111111111111', '911222333', 'Enel Distribución', 'ELECTRICIDAD', 'SUM-112094',
                                      64.00, '2026-12-18', false),
                                     ('b2222222-2222-2222-2222-222222222222', '911222333', 'Claro Hogar', 'INTERNET', 'CL-559102', 89.00,
                                      '2026-12-12', false);