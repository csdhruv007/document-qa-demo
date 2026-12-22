CREATE TABLE documents (
    id         uuid PRIMARY KEY,
    title      text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE passages (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    document_id uuid NOT NULL REFERENCES documents ON DELETE CASCADE,
    position    int NOT NULL,
    content     text NOT NULL,
    -- Normalised to length 1, so the dot product of two embeddings is their cosine similarity.
    embedding   real[] NOT NULL,
    UNIQUE (document_id, position)
);
