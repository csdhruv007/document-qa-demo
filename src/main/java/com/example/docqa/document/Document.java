package com.example.docqa.document;

import java.time.OffsetDateTime;
import java.util.UUID;

public record Document(UUID id, String title, int passages, OffsetDateTime createdAt) {}
