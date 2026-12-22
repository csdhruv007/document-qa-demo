package com.example.docqa.question;

import com.example.docqa.document.DocumentService;
import com.example.docqa.document.Passage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class QuestionController {

    record Question(@NotBlank @Size(max = 500) String question) {}

    record Result(Answer answer, List<Passage> passages) {}

    private final DocumentService documents;
    private final AnswerGenerator generator;

    QuestionController(DocumentService documents, AnswerGenerator generator) {
        this.documents = documents;
        this.generator = generator;
    }

    @PostMapping("/api/questions")
    Result ask(@Valid @RequestBody Question request) {
        List<Passage> passages = documents.search(request.question());
        Answer answer = passages.isEmpty()
                ? Answer.noMatch()
                : generator.answer(request.question(), passages);
        return new Result(answer, passages);
    }
}
