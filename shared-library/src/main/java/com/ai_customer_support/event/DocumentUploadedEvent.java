package com.ai_customer_support.event;

import java.time.Instant;
import java.util.UUID;

public record DocumentUploadedEvent(
    UUID eventId,
    Instant occurredAt,
    String eventVersion,
    String companyId,
    String documentId,
    String documentName,
    String documentType) {


    public static DocumentUploadedEvent create(String companyId, String documentId, String documentName, String documentType) {
        return new DocumentUploadedEvent(
            UUID.randomUUID(),
            Instant.now(),
            "1.0",
            companyId,
            documentId,
            documentName,
            documentType
        );
    }
}
