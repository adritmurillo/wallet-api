CREATE TABLE wallets (
                         id UUID PRIMARY KEY,
                         phone_number VARCHAR(20) NOT NULL UNIQUE,
                         owner_name VARCHAR(100) NOT NULL,
                         balance NUMERIC(15, 2) NOT NULL CHECK (balance >= 0),
                         created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- 2. Tabla de Boletas / Comprobantes de Yapeo (TransferRepositoryPort)
CREATE TABLE transfers (
                           id UUID PRIMARY KEY,
                           idempotency_key VARCHAR(100) NOT NULL UNIQUE,
                           sender_wallet_id UUID NOT NULL REFERENCES wallets(id),
                           receiver_wallet_id UUID NOT NULL REFERENCES wallets(id),
                           amount NUMERIC(15, 2) NOT NULL CHECK (amount >= 1.00),
                           description VARCHAR(150) NOT NULL,
                           destination_platform VARCHAR(20) NOT NULL,
                           operation_number VARCHAR(20) NOT NULL,
                           security_code VARCHAR(10) NOT NULL,
                           status VARCHAR(20) NOT NULL,
                           created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_transfers_sender_created ON transfers (sender_wallet_id, created_at DESC);
CREATE INDEX idx_transfers_receiver_created ON transfers (receiver_wallet_id, created_at DESC);


INSERT INTO wallets (id, phone_number, owner_name, balance, created_at) VALUES
                                                                            ('11111111-1111-1111-1111-111111111111', '999888777', 'Joaquin Tumba', 1250.00, NOW()),
                                                                            ('22222222-2222-2222-2222-222222222222', '911222333', 'Maria Lopez', 340.50, NOW()),
                                                                            ('33333333-3333-3333-3333-333333333333', '922333444', 'Carlos Mendoza', 85.00, NOW()),
                                                                            ('44444444-4444-4444-4444-444444444444', '933444555', 'Ana Torres', 620.00, NOW());

