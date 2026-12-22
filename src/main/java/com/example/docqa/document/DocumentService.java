package com.example.docqa.document;

import com.example.docqa.AppProperties;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class DocumentService {

    private final DocumentRepository documents;
    private final EmbeddingModel embeddings;
    private final TransactionTemplate transaction;
    private final AppProperties.Retrieval retrieval;

    DocumentService(DocumentRepository documents, EmbeddingModel embeddings, TransactionTemplate transaction,
            AppProperties properties) {
        this.documents = documents;
        this.embeddings = embeddings;
        this.transaction = transaction;
        this.retrieval = properties.retrieval();
    }

    Document add(String title, String content) {
        List<String> passages = PassageSplitter.split(content);
        // Embedding is the slow part, so it happens before the transaction opens.
        List<Embedding> vectors = embeddings.embedAll(passages.stream().map(TextSegment::from).toList()).content();

        UUID id = UUID.randomUUID();
        transaction.executeWithoutResult(status -> {
            documents.insert(id, title.strip());
            for (int i = 0; i < passages.size(); i++) {
                documents.insertPassage(id, i, passages.get(i), vectors.get(i).vector());
            }
        });
        return documents.find(id).orElseThrow();
    }

    List<Document> list() {
        return documents.findAll();
    }

    boolean delete(UUID id) {
        return documents.delete(id);
    }

    /** The passages closest in meaning to the question, best first. Empty when nothing is close enough. */
    public List<Passage> search(String question) {
        float[] vector = embeddings.embed(question).content().vector();
        return documents.search(vector, retrieval.minScore(), retrieval.maxPassages());
    }
}
