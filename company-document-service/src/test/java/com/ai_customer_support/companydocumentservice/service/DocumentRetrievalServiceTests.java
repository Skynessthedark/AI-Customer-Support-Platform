package com.ai_customer_support.companydocumentservice.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.document.Document;

import com.ai_customer_support.companydocumentservice.config.property.SimilaritySearchProperties;
import com.ai_customer_support.companydocumentservice.dto.CompanyDto;
import com.ai_customer_support.companydocumentservice.exception.CompanyServiceNetworkException;

@ExtendWith(MockitoExtension.class)
public class DocumentRetrievalServiceTests {

    private DocumentRetrievalService retrievalService;

    @Mock
    private VectorStore vectorStore;

    @Mock
    private RestService restService;

    @BeforeEach
    void setUp() {
        SimilaritySearchProperties props = new SimilaritySearchProperties();
        props.setTopK(3);
        props.setThreshold(0.5);
        retrievalService = new DocumentRetrievalService(restService, props, vectorStore);
    }

    @Test
    void shouldReturnSimilaritySearchWhenGivenValidData() {
        //Given
        String companyId = "12345-12345";
        String message = "Sample message";
        List<Document> docs = new ArrayList<>();
        docs.add(new Document("Sample"));
        docs.add(new Document("Context"));

        //when
        when(restService.getCompany(any())).thenReturn(getSampleCompany(companyId));
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(docs);
        
        //then
        String result = retrievalService.getSimilarContext(companyId, message);

        Assertions.assertThat(result).isNotBlank();
        Assertions.assertThat(result).isEqualTo("Sample\nContext");
    }

    @Test
    void shouldReturnNullWhenNoSimilarityContextFound() {
        // Given
        String companyId = "12345-12345";
        String message = "Sample message";
        List<Document> docs = new ArrayList<>();

        // when
        when(restService.getCompany(any())).thenReturn(getSampleCompany(companyId));
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(docs);

        // then
        String result = retrievalService.getSimilarContext(companyId, message);

        Assertions.assertThat(result).isNull();
    }

    @Test
    void shouldReturnNullWhenCompanyIsEmpty() {
        // Given
        String companyId = "12345-12345";
        String message = "Sample message";
        
        when(restService.getCompany(any())).thenReturn(null);

        // then
        String result = retrievalService.getSimilarContext(companyId, message);

        Assertions.assertThat(result).isNull();
        verify(vectorStore, never()).similaritySearch(any(SearchRequest.class));
    }

    @Test
    void shouldReturnNullWhenCompanyServisIsUnavailable() {
        // Given
        String companyId = "12345-12345";
        String message = "Sample message";

        when(restService.getCompany(companyId)).thenAnswer(invocation -> {
            throw new CompanyServiceNetworkException(
                    "Company service gateway connection timed out.", new RuntimeException());
        });

        // then
        String result = retrievalService.getSimilarContext(companyId, message);

        Assertions.assertThat(result).isNull();
        verify(vectorStore, never()).similaritySearch(any(SearchRequest.class));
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
}
