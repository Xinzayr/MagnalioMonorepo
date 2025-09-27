-- Campos para seguimiento de aprobación externa
ALTER TABLE payments ADD COLUMN IF NOT EXISTS approval_id UUID NULL;
ALTER TABLE payments ADD COLUMN IF NOT EXISTS approval_at TIMESTAMP WITH TIME ZONE NULL;

-- Si hay registros PENDING_APPROVAL antiguos sin soporte, mantener status actuales
CREATE INDEX IF NOT EXISTS idx_payments_approval ON payments(approval_id);
