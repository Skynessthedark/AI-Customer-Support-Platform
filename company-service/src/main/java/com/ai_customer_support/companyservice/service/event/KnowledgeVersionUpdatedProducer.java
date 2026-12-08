package com.ai_customer_support.companyservice.service.event;

import com.ai_customer_support.constant.KafkaTopics;
import com.ai_customer_support.event.KnowledgeVersionUpdatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service 
public class KnowledgeVersionUpdatedProducer {

    private static final Logger LOGGER = LoggerFactory.getLogger(KnowledgeVersionUpdatedProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KnowledgeVersionUpdatedProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public CompletableFuture<SendResult<String, Object>> publish(KnowledgeVersionUpdatedEvent event) {
        LOGGER.info("[EVENT-ID: {}] Publishing knowledge version updated event for Company [{}] and Document ID [{}].",
                event.eventId(), event.companyId(), event.documentId());
        return kafkaTemplate.send(KafkaTopics.KNOWLEDGE_VERSION_UPDATED, event.documentId(), event);
    }
}
