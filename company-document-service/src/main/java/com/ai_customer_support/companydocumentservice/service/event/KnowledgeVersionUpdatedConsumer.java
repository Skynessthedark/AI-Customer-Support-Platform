package com.ai_customer_support.companydocumentservice.service.event;

import com.ai_customer_support.companydocumentservice.model.CreationStatus;
import com.ai_customer_support.companydocumentservice.service.DocumentPersistenceService;
import com.ai_customer_support.constant.KafkaGroups;
import com.ai_customer_support.constant.KafkaTopics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.ai_customer_support.event.KnowledgeVersionUpdatedEvent;

@Service 
public class KnowledgeVersionUpdatedConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(KnowledgeVersionUpdatedConsumer.class);

    private final DocumentPersistenceService documentPersistenceService;

    public KnowledgeVersionUpdatedConsumer(DocumentPersistenceService documentPersistenceService) {
        this.documentPersistenceService = documentPersistenceService;
    }

    @KafkaListener(topics = KafkaTopics.KNOWLEDGE_VERSION_UPDATED, groupId = KafkaGroups.COMPANY)
    public void consumeKnowledgeVersionUpdatedEvent(KnowledgeVersionUpdatedEvent event) {
        LOGGER.info("[[EVENT-ID: {}]] Knowledge version of Company [{}] updated for document: {}", 
            event.eventId(), event.companyId(), event.documentId());

        documentPersistenceService.changeDocumentStatus(event.documentId(), CreationStatus.COMPLETED);
    }
}
