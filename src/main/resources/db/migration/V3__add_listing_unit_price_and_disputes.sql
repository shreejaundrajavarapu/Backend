ALTER TABLE material_listings
    ADD COLUMN unit_price DECIMAL(12,2) NULL;

CREATE TABLE IF NOT EXISTS disputes (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    exchange_id BIGINT NOT NULL,
    created_by_id BIGINT NOT NULL,
    reason VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    evidence_url VARCHAR(500) NOT NULL,
    status ENUM('OPEN','APPROVED','REJECTED') NOT NULL DEFAULT 'OPEN',
    previous_exchange_status VARCHAR(30) NULL,
    verifier_id BIGINT NULL,
    verifier_notes TEXT NULL,
    resolved_quantity DECIMAL(12,2) NULL,
    created_at TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at DATETIME NULL,
    CONSTRAINT fk_disputes_exchange FOREIGN KEY (exchange_id) REFERENCES exchanges(id),
    CONSTRAINT fk_disputes_created_by FOREIGN KEY (created_by_id) REFERENCES users(id),
    CONSTRAINT fk_disputes_verifier FOREIGN KEY (verifier_id) REFERENCES users(id)
);
