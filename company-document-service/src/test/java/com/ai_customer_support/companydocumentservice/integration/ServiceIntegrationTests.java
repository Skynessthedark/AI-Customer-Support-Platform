package com.ai_customer_support.companydocumentservice.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.ai_customer_support.companydocumentservice.config.property.DocumentLoaderProperties;
import com.ai_customer_support.companydocumentservice.dto.CompanyDocumentInfo;
import com.ai_customer_support.companydocumentservice.dto.CompanyDto;
import com.ai_customer_support.companydocumentservice.model.CompanyDocument;
import com.ai_customer_support.companydocumentservice.repository.CompanyDocumentRepository;
import com.ai_customer_support.companydocumentservice.service.CompanyDocumentService;
import com.ai_customer_support.companydocumentservice.service.RestService;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.assertj.core.api.Assertions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;

@Testcontainers
@SpringBootTest
public class ServiceIntegrationTests {

    @MockitoBean
    private RestService restService;

    @MockitoBean
    private VectorStore vectorStore;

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
        companyDocumentService = new CompanyDocumentService(vectorStore,
                 props, companyDocumentRepository, restService);
        
        companyDocumentRepository.deleteAll();
    }

    @Test
    void shouldDocumentsSavedToDatabaseSuccessfully(){
        companyDocumentServiceSetUp();

        //Given
        String companyId = "12345-12345";
        CompanyDto sampleCompany = getSampleCompany(companyId);

        //when
        when(restService.getCompany(any())).thenReturn(sampleCompany);
        
        //then
        boolean result = companyDocumentService.uploadDocument(getMockFile(), getMockDocumentInfo());

        Assertions.assertThat(result).isTrue();
        verify(restService, times(1)).increaseAndUpdateKnowledgeVersion(companyId);
        verify(vectorStore).add(any());

        CompanyDocument savedDocument = companyDocumentRepository.findByCompanyId(companyId).get(0);
        Assertions.assertThat(savedDocument.getDocumentTitle()).isEqualTo("test-file");
    }

    private CompanyDto getSampleCompany(String companyId) {
        return new CompanyDto(companyId,
                "Sample Company", "auth@samplecorp.com",
                null, null, 1, LocalDateTime.now(), LocalDateTime.now());
    }

    private MockMultipartFile getMockFile(){
        return new MockMultipartFile("file", "report.pdf", "application/pdf", "content".getBytes());
    }

    private CompanyDocumentInfo getMockDocumentInfo(){
        return new CompanyDocumentInfo("12345-12345",
         "test-file", 
         "auth@samplecorp.com");
    }
}
