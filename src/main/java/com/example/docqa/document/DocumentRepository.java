package com.example.docqa.document;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class DocumentRepository {

    private static final String SELECT = """
            SELECT d.id, d.title, d.created_at, count(p.id) AS passages
            FROM documents d LEFT JOIN passages p ON p.document_id = d.id
            """;

    private final JdbcClient db;

    DocumentRepository(JdbcClient db) {
        this.db = db;
    }

    void insert(UUID id, String title) {
        db.sql("INSERT INTO documents (id, title) VALUES (?, ?)").params(id, title).update();
    }

    void insertPassage(UUID documentId, int position, String content, float[] embedding) {
        db.sql("INSERT INTO passages (document_id, position, content, embedding) VALUES (?, ?, ?, ?)")
                .params(documentId, position, content, embedding)
                .update();
    }

    List<Document> findAll() {
        return db.sql(SELECT + "GROUP BY d.id ORDER BY d.created_at DESC, d.id").query(Document.class).list();
    }

    Optional<Document> find(UUID id) {
        return db.sql(SELECT + "WHERE d.id = ? GROUP BY d.id").param(id).query(Document.class).optional();
    }

    boolean delete(UUID id) {
        return db.sql("DELETE FROM documents WHERE id = ?").param(id).update() > 0;
    }

    /**
     * Compares the question with every passage. That is exact and fast enough for thousands of passages;
     * beyond that, the pgvector extension with an index is the next step.
     *
     * <p>The products are computed as float8 because very small real values make PostgreSQL fail with an underflow.
     */
    List<Passage> search(float[] question, double minScore, int limit) {
        return db.sql("""
                SELECT * FROM (
                    SELECT d.id AS document_id, d.title AS document_title, p.content, p.id,
                           (SELECT sum(a::float8 * b) FROM unnest(p.embedding, CAST(:question AS real[])) AS v(a, b)) AS score
                    FROM passages p JOIN documents d ON d.id = p.document_id
                ) scored
                WHERE score >= :minScore
                ORDER BY score DESC, id
                LIMIT :limit""")
                .param("question", question)
                .param("minScore", minScore)
                .param("limit", limit)
                .query((row, n) -> new Passage(
                        row.getObject("document_id", UUID.class),
                        row.getString("document_title"),
                        row.getString("content"),
                        row.getDouble("score")))
                .list();
    }
}
