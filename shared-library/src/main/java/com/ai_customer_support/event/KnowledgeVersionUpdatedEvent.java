package com.ai_customer_support.event;

import java.time.Instant;
import java.util.UUID;

public record KnowledgeVersionUpdatedEvent(
    String eventId,
    Instant occurredAt,
    String eventVersion,
    String companyId,
    int oldVersion,
    int currentVersion,
    String documentId) {


    public static KnowledgeVersionUpdatedEvent create(String companyId, String documentId,
             int oldVersion, int currentVersion) {
        return new KnowledgeVersionUpdatedEvent(
            UUID.randomUUID().toString(),
            Instant.now(),
            "1.0",
            companyId,
            oldVersion,
            currentVersion,
            documentId
        );
    }
}
