package com.ai_customer_support.companydocumentservice.service.event;

import com.ai_customer_support.constant.KafkaTopics;
import com.ai_customer_support.event.DocumentEmbeddedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class DocumentEmbeddedEventProducer {

    private static final Logger LOGGER = LoggerFactory.getLogger(DocumentEmbeddedEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public DocumentEmbeddedEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, Object>> publish(DocumentEmbeddedEvent event) {
        LOGGER.info("[EVENT-ID: {}] Publishing document embedded event for Company [{}] with document ID: {}",
             event.eventId(), event.companyId(), event.documentId());
        return kafkaTemplate.send(KafkaTopics.DOCUMENT_EMBEDDED, event.documentId(), event);
    }
    
}
