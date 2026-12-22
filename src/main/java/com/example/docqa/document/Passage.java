package com.example.docqa.document;

import java.util.UUID;

/** A piece of a document, with its similarity to the question it was found for. */
public record Passage(UUID documentId, String documentTitle, String content, double score) {}
