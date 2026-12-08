package com.ai_customer_support.companyservice.service;

import com.ai_customer_support.companyservice.model.Company;
import com.ai_customer_support.companyservice.repository.CompanyRepository;
import com.ai_customer_support.companyservice.service.event.KnowledgeVersionUpdatedProducer;
import com.ai_customer_support.constant.KafkaTopics;
import com.ai_customer_support.event.DocumentEmbeddedEvent;
import com.ai_customer_support.event.KnowledgeVersionUpdatedEvent;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.awaitility.Awaitility.await;

@Testcontainers
@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = KafkaTopics.KNOWLEDGE_VERSION_UPDATED)
public class KafkaIntegrationTests {

    private CompanyService companyService;
    private KnowledgeVersionUpdatedProducer knowledgeVersionUpdatedProducer;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private CompanyRepository companyRepository;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:15-alpine");

    @BeforeEach
    void setUp() {
        knowledgeVersionUpdatedProducer = new KnowledgeVersionUpdatedProducer(kafkaTemplate);
        companyService = new CompanyService(companyRepository, knowledgeVersionUpdatedProducer);

        companyRepository.deleteAll();
    }

    @Test
    public void shouldPublishKnowledgeVersionUpdatedEventWhenGivenValidInfo() {
        // Given
        String companyId = saveSampleCompany();
        String documentId = "123-123";

        // when
        Consumer<String, KnowledgeVersionUpdatedEvent> testConsumer = getKnowledgeVersionUpdatedEventConsumer();

        try (testConsumer) {
            embeddedKafkaBroker.consumeFromAnEmbeddedTopic(testConsumer, KafkaTopics.KNOWLEDGE_VERSION_UPDATED);
            companyService.increaseKnowledgeVersionAfterDocumentEmbedding(getSampleEvent(companyId, documentId));

            ConsumerRecord<String, KnowledgeVersionUpdatedEvent> record =
                    KafkaTestUtils.getSingleRecord(testConsumer, KafkaTopics.KNOWLEDGE_VERSION_UPDATED, Duration.ofSeconds(5));

            Assertions.assertThat(record.key()).isEqualTo(documentId);
            Assertions.assertThat(record.value().companyId()).isEqualTo(companyId);

            await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
                Company updated = companyRepository.findById(companyId).orElseThrow();
                Assertions.assertThat(updated.getKnowledgeVersion()).isEqualTo(1);
            });
        }
    }

    private DocumentEmbeddedEvent getSampleEvent(String companyId, String documentId) {
        return DocumentEmbeddedEvent.create(companyId, documentId, "");
    }

    private String saveSampleCompany() {
        Company newCompany = new Company();
        newCompany.setName("Sample Company");
        newCompany.setAuthorizedPersonEmail("auth@test.com");

        return companyRepository.save(newCompany).getId();
    }

    private Consumer<String, KnowledgeVersionUpdatedEvent> getKnowledgeVersionUpdatedEventConsumer() {
        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps(embeddedKafkaBroker,
                "test-group-" + UUID.randomUUID(), true);
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JacksonJsonDeserializer.class);
        consumerProps.put(JacksonJsonDeserializer.TRUSTED_PACKAGES, "*");
        consumerProps.put(JacksonJsonDeserializer.USE_TYPE_INFO_HEADERS, false);
        consumerProps.put(JacksonJsonDeserializer.VALUE_DEFAULT_TYPE, KnowledgeVersionUpdatedEvent.class.getName());

        return new DefaultKafkaConsumerFactory<String, KnowledgeVersionUpdatedEvent>(consumerProps).createConsumer();
    }
}
