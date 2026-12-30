CREATE TABLE soumissions (
    id BIGSERIAL PRIMARY KEY,
    projet VARCHAR(100) NOT NULL,
    version VARCHAR(32) NOT NULL,
    commit_sha VARCHAR(64) NOT NULL,
    statut VARCHAR(32) NOT NULL,
    build_number INTEGER,
    image_digest VARCHAR(128),
    product_label BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_projet_commit UNIQUE (projet, commit_sha)
);
