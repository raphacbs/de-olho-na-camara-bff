ALTER TABLE camara_deputados.party
    ADD COLUMN IF NOT EXISTS camara_id INTEGER,
    ADD COLUMN IF NOT EXISTS logo_url VARCHAR(500),
    ADD COLUMN IF NOT EXISTS uri VARCHAR(255),
    ADD COLUMN IF NOT EXISTS in_exercise BOOLEAN NOT NULL DEFAULT false;

ALTER TABLE camara_deputados.party
    DROP CONSTRAINT IF EXISTS party_electoral_number_key;

ALTER TABLE camara_deputados.party
    ALTER COLUMN electoral_number DROP NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_party_camara_id
    ON camara_deputados.party (camara_id);

CREATE SEQUENCE IF NOT EXISTS camara_deputados.party_id_seq;

SELECT setval(
    'camara_deputados.party_id_seq',
    GREATEST((SELECT COALESCE(MAX(id), 0) FROM camara_deputados.party), 1)
);

ALTER TABLE camara_deputados.party
    ALTER COLUMN id SET DEFAULT nextval('camara_deputados.party_id_seq');

ALTER SEQUENCE camara_deputados.party_id_seq OWNED BY camara_deputados.party.id;

INSERT INTO camara_deputados.sync_schedule (flow_name, cron_expression, enabled)
VALUES ('Parties', '0 0 22 * * *', true)
ON CONFLICT (flow_name) DO NOTHING;
