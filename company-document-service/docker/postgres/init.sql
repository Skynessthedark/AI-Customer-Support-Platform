CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS company_documents (
    id VARCHAR(255) PRIMARY KEY,
    document_title VARCHAR(255),
    company_id VARCHAR(255) NOT NULL,
    creation_status VARCHAR(255),
    created_at TIMESTAMP,
    updated_at TIMESTAMP,

    CONSTRAINT fk_company_documents_company
        FOREIGN KEY (company_id)
        REFERENCES companies(id)
);

ALTER TABLE company_documents ADD COLUMN IF NOT EXISTS creation_status VARCHAR(255);