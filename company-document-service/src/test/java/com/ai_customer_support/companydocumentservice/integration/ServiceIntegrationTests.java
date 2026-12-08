package com.ai_customer_support.companydocumentservice.integration;

import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.ai_customer_support.companydocumentservice.model.CreationStatus;
import com.ai_customer_support.companydocumentservice.service.DocumentPersistenceService;
import com.ai_customer_support.companydocumentservice.service.event.DocumentEmbeddedEventProducer;
import com.ai_customer_support.constant.KafkaTopics;
import com.ai_customer_support.event.DocumentEmbeddedEvent;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.ai_customer_support.companydocumentservice.config.property.DocumentLoaderProperties;
import com.ai_customer_support.companydocumentservice.dto.CompanyDocumentInfo;
import com.ai_customer_support.companydocumentservice.dto.CompanyDto;
import com.ai_customer_support.companydocumentservice.model.CompanyDocument;
import com.ai_customer_support.companydocumentservice.repository.CompanyDocumentRepository;
import com.ai_customer_support.companydocumentservice.service.CompanyDocumentService;
import com.ai_customer_support.companydocumentservice.service.RestService;

@Testcontainers
@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = KafkaTopics.DOCUMENT_EMBEDDED)
public class ServiceIntegrationTests {

    @MockitoBean
    private RestService restService;

    @MockitoBean
    private VectorStore vectorStore;

    private DocumentEmbeddedEventProducer  documentEmbeddedEventProducer;

    private DocumentPersistenceService  documentPersistenceService;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:15-alpine");

    @Autowired
    private CompanyDocumentRepository companyDocumentRepository;

    private CompanyDocumentService companyDocumentService;

    void companyDocumentServiceSetUp() {
        DocumentLoaderProperties props = new DocumentLoaderProperties();
        props.setFileAllowedContentTypes(List.of("application/pdf"));
        props.setChunkSize(200);
        props.setMinChunkSizeChars(600);
        props.setChunkMaxNum(100);

        documentEmbeddedEventProducer = new DocumentEmbeddedEventProducer(kafkaTemplate);
        documentPersistenceService = new DocumentPersistenceService(companyDocumentRepository);

        companyDocumentService = new CompanyDocumentService(vectorStore,
                props, companyDocumentRepository, restService,
                documentEmbeddedEventProducer, documentPersistenceService);

        companyDocumentRepository.deleteAll();
    }

    @Test
    void shouldDocumentsSavedToDatabaseSuccessfully() {
        companyDocumentServiceSetUp();

        // Given
        String companyId = "12345-12345";
        CompanyDto sampleCompany = getSampleCompany(companyId);

        // when
        when(restService.getCompany(any())).thenReturn(sampleCompany);
        when(documentEmbeddedEventProducer.publish(any()))
                .thenReturn(CompletableFuture.completedFuture(null));

        // then
        boolean result = companyDocumentService.uploadDocument(getMockFile(), getMockDocumentInfo());

        Assertions.assertThat(result).isTrue();
        verify(vectorStore).add(any());

        CompanyDocument savedDocument = companyDocumentRepository.findByCompanyId(companyId).getFirst();
        Assertions.assertThat(savedDocument.getDocumentTitle()).isEqualTo("test-file");
    }

    @Test
    void shouldPublishEventAndUpdateStatusToProcessing() {
        companyDocumentServiceSetUp();

        // Given
        String companyId = "12345-12345";
        CompanyDto sampleCompany = getSampleCompany(companyId);

        // when
        when(restService.getCompany(any())).thenReturn(sampleCompany);

        Consumer<String, DocumentEmbeddedEvent> testConsumer = getDocumentEmbeddedConsumer();

        try (testConsumer) {
            embeddedKafkaBroker.consumeFromAnEmbeddedTopic(testConsumer, KafkaTopics.DOCUMENT_EMBEDDED);
            boolean result = companyDocumentService.uploadDocument(getMockFile(), getMockDocumentInfo());

            Assertions.assertThat(result).isTrue();
            CompanyDocument savedDocument = companyDocumentRepository.findByCompanyId(companyId).getFirst();

            ConsumerRecord<String, DocumentEmbeddedEvent> record =
                    KafkaTestUtils.getSingleRecord(testConsumer, KafkaTopics.DOCUMENT_EMBEDDED, Duration.ofSeconds(5));

            Assertions.assertThat(record.key()).isEqualTo(savedDocument.getId());
            Assertions.assertThat(record.value().documentId()).isEqualTo(savedDocument.getId());

            await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
                CompanyDocument updated = companyDocumentRepository.findById(savedDocument.getId()).orElseThrow();
                Assertions.assertThat(updated.getCreationStatus()).isEqualTo(CreationStatus.PROCESSING);
            });
        }
    }

    private Consumer<String, DocumentEmbeddedEvent> getDocumentEmbeddedConsumer() {
        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps(embeddedKafkaBroker,
                "test-group-" + UUID.randomUUID(), true);
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JacksonJsonDeserializer.class);
        consumerProps.put(JacksonJsonDeserializer.TRUSTED_PACKAGES, "*");

        return new DefaultKafkaConsumerFactory<String, DocumentEmbeddedEvent>(consumerProps).createConsumer();
    }

    private CompanyDto getSampleCompany(String companyId) {
        return new CompanyDto(companyId,
                "Sample Company", "auth@samplecorp.com",
                null, null, 1, LocalDateTime.now(), LocalDateTime.now());
    }

    private MockMultipartFile getMockFile() {
        return new MockMultipartFile("file", "report.pdf", "application/pdf", "content".getBytes());
    }

    private CompanyDocumentInfo getMockDocumentInfo() {
        return new CompanyDocumentInfo("12345-12345",
                "test-file",
                "auth@samplecorp.com");
    }
}
