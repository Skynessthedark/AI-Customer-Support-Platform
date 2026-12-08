package com.ai_customer_support.companyservice.service.event;

import com.ai_customer_support.companyservice.service.CompanyService;
import com.ai_customer_support.constant.KafkaTopics;
import com.ai_customer_support.event.DocumentEmbeddedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class DocumentEmbeddedEventConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(DocumentEmbeddedEventConsumer.class);

    private final CompanyService companyService;

    public DocumentEmbeddedEventConsumer(CompanyService companyService) {
        this.companyService = companyService;
    }

    @KafkaListener(topics = KafkaTopics.DOCUMENT_EMBEDDED, groupId = "document-group")
    public void consumeDocumentEmbeddedEvent(DocumentEmbeddedEvent event) {
        LOGGER.info("[[EVENT-ID: {}]] Document embedded with ID [{}] for Company [{}].",
                event.eventId(), event.documentId(), event.companyId());
        companyService.increaseKnowledgeVersionAfterDocumentEmbedding(event);
    }
    
}
