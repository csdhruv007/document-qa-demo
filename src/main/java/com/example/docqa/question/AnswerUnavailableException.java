package com.example.docqa.question;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Becomes an error response with a message that is safe to show. The cause is only logged. */
class AnswerUnavailableException extends ResponseStatusException {

    AnswerUnavailableException(HttpStatus status, String message, Throwable cause) {
        super(status, message, cause);
    }
}
