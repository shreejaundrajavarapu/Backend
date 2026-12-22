ALTER TABLE handover_proofs
    ADD COLUMN verification_status ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
    ADD COLUMN verification_notes TEXT NULL;
