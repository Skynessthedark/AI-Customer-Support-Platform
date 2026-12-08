package com.ai_customer_support.event;

import java.time.Instant;
import java.util.UUID;

public record DocumentEmbeddedEvent(
    String eventId,
    Instant occurredAt,
    String eventVersion,
    String companyId,
    String documentId,
    String documentTitle) {


    public static DocumentEmbeddedEvent create(String companyId, String documentId, String documentTitle) {
        return new DocumentEmbeddedEvent(
            UUID.randomUUID().toString(),
            Instant.now(),
            "1.0",
            companyId,
            documentId,
            documentTitle
        );
    }
}
