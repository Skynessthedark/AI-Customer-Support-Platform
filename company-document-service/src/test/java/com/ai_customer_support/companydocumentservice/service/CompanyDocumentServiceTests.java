package com.ai_customer_support.companydocumentservice.service;

import java.time.LocalDateTime;
import java.util.List;

import com.ai_customer_support.companydocumentservice.service.event.DocumentEmbeddedEventProducer;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.mock.web.MockMultipartFile;

import com.ai_customer_support.companydocumentservice.config.property.DocumentLoaderProperties;
import com.ai_customer_support.companydocumentservice.dto.CompanyDocumentInfo;
import com.ai_customer_support.companydocumentservice.dto.CompanyDto;
import com.ai_customer_support.companydocumentservice.exception.CompanyServiceNetworkException;
import com.ai_customer_support.companydocumentservice.model.CompanyDocument;
import com.ai_customer_support.companydocumentservice.repository.CompanyDocumentRepository;

@ExtendWith(MockitoExtension.class)
public class CompanyDocumentServiceTests {

    private CompanyDocumentService companyDocumentService;

    @Mock
    private VectorStore vectorStore;

    @Mock
    private RestService restService;

    @Mock
    private CompanyDocumentRepository documentRepository;

    @Mock
    private DocumentEmbeddedEventProducer documentEmbeddedEventProducer;

    @Mock
    private DocumentPersistenceService  documentPersistenceService;


    @BeforeEach
    void setUp() {
        DocumentLoaderProperties props = new DocumentLoaderProperties();
        props.setFileAllowedContentTypes(List.of("application/pdf"));
        props.setChunkSize(200);
        props.setMinChunkSizeChars(600);
        props.setChunkMaxNum(100);
        companyDocumentService = new CompanyDocumentService(vectorStore,
                props, documentRepository, restService,
                documentEmbeddedEventProducer, documentPersistenceService);
    }

    @Test
    void shouldUploadGivenDocumentSuccessfully() {
        //Given
        CompanyDto sampleCompany = getSampleCompany("12345-12345");
        CompanyDocument companyDocument = getSampleCompanyDocument();

        //when
        when(restService.getCompany(any())).thenReturn(sampleCompany);
        when(documentRepository.save(any())).thenReturn(companyDocument);
        
        //then
        boolean result = companyDocumentService.uploadDocument(getMockFile(), getMockDocumentInfo());

        Assertions.assertThat(result).isTrue();
    }

    @Test
    void shouldUploadFailWhenNoCompanyFound() {
        // when
        when(restService.getCompany(any())).thenReturn(null);

        //then
        boolean result = companyDocumentService.uploadDocument(getMockFile(), getMockDocumentInfo());
        Assertions.assertThat(result).isFalse();
        verify(vectorStore, never()).add(any());
    }

    @Test
    void shouldUploadFailWhenGivenInvalidAuthorizerEmail() {

        // when
        when(restService.getCompany(any()))
            .thenReturn(getSampleCompany("12345-12345", "auth@failtest.com"));

        // then
        boolean result = companyDocumentService.uploadDocument(getMockFile(), getMockDocumentInfo());
        Assertions.assertThat(result).isFalse();
        verify(vectorStore, never()).add(any());
    }

    @Test
    void shouldReturnNetworkExceptionWhenServiceIsUnavailable() {
        String companyId = "12345-12345";

        when(restService.getCompany(companyId)).thenAnswer(invocation -> {
            throw new CompanyServiceNetworkException(
                    "Company service gateway connection timed out.", new RuntimeException());
        });

        // then
        Assertions.assertThatThrownBy(() -> companyDocumentService.uploadDocument(getMockFile(), getMockDocumentInfo()))
                .isInstanceOf(CompanyServiceNetworkException.class);
        verify(vectorStore, never()).add(any());
    }

    @Test
    void shouldVectorStoreFailWhenGivenEmptyDocument() {
        // Given
        CompanyDto sampleCompany = getSampleCompany("12345-12345");
        CompanyDocument companyDocument = getSampleCompanyDocument();

        // when
        when(restService.getCompany(any())).thenReturn(sampleCompany);
        when(documentRepository.save(any())).thenReturn(companyDocument);
        
        doThrow(new RuntimeException("VectorStore hatası"))
            .when(vectorStore).add(any());

        boolean result = companyDocumentService.uploadDocument(getMockFile(), getMockDocumentInfo());

        Assertions.assertThat(result).isFalse();
    }

    private CompanyDto getSampleCompany(String companyId){
        return getSampleCompany(companyId, "auth@samplecorp.com");
    }

    private CompanyDto getSampleCompany(String companyId, String authMail) {
        return new CompanyDto(companyId,
                "Sample Company", 
                authMail,
                null, null, 1,
                LocalDateTime.now(), LocalDateTime.now());
    }

    private MockMultipartFile getMockFile(){
        return new MockMultipartFile("file", "report.pdf", "application/pdf", "content".getBytes());
    }

    private CompanyDocumentInfo getMockDocumentInfo(){
        return new CompanyDocumentInfo("12345-12345",
         "test-file", 
         "auth@samplecorp.com");
    }

    private CompanyDocument getSampleCompanyDocument() {
        CompanyDocument doc = new CompanyDocument();
        doc.setId("123-123");
        doc.setCompanyId("12345-12345");
        doc.setDocumentTitle("test-file");
        return doc;
    }
}
