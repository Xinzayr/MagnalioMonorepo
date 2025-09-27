-- Base de datos objetivo: maglinum (perfil local-pg)
-- Si no existe, docker-compose la crea al iniciar el contenedor.
CREATE TABLE IF NOT EXISTS providers (
    id UUID PRIMARY KEY,
    company_name VARCHAR(255) NOT NULL,
    contact_name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(64),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

-- Pagos
CREATE TABLE IF NOT EXISTS payments (
    id UUID PRIMARY KEY,
    provider_id UUID NOT NULL REFERENCES providers(id) ON DELETE RESTRICT,
    amount NUMERIC(19,2) NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    paid_at TIMESTAMP WITH TIME ZONE NULL,
    description VARCHAR(512)
);

-- Índices útiles
CREATE INDEX IF NOT EXISTS idx_payments_status ON payments(status);
CREATE INDEX IF NOT EXISTS idx_payments_provider ON payments(provider_id);
CREATE INDEX IF NOT EXISTS idx_providers_company ON providers(company_name);
