ALTER TABLE business_profiles
    ADD COLUMN gstin VARCHAR(15) NULL,
    ADD COLUMN gstin_verification_status ENUM('PENDING','VALID','INVALID') NOT NULL DEFAULT 'PENDING',
    ADD COLUMN gstin_verification_notes TEXT NULL,
    ADD COLUMN gstin_verified_by BIGINT NULL,
    ADD COLUMN gstin_verified_at DATETIME NULL;

ALTER TABLE exchanges
    ADD COLUMN buyer_schedule_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN supplier_schedule_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN schedule_locked BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN reschedule_requested_by BIGINT NULL,
    ADD COLUMN reschedule_proposed_slot DATETIME NULL;

ALTER TABLE handover_proofs
    ADD COLUMN buyer_proof_url VARCHAR(500) NULL,
    ADD COLUMN supplier_proof_url VARCHAR(500) NULL;
