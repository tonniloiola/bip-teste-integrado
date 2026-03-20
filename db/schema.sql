-- ============================================================
-- schema.sql — Beneficio DB Schema
-- ============================================================

CREATE TABLE IF NOT EXISTS BENEFICIO (
    ID          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    NOME        VARCHAR(100)   NOT NULL,
    DESCRICAO   VARCHAR(255),
    VALOR       DECIMAL(15,2)  NOT NULL CHECK (VALOR >= 0),
    ATIVO       BOOLEAN        DEFAULT TRUE,
    VERSION     BIGINT         DEFAULT 0,
    CREATED_AT  TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    UPDATED_AT  TIMESTAMP      DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_beneficio_ativo ON BENEFICIO(ATIVO);
CREATE INDEX IF NOT EXISTS idx_beneficio_nome  ON BENEFICIO(NOME);
