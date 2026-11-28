package com.ai_customer_support.companydocumentservice.repository;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.ai_customer_support.companydocumentservice.model.CompanyDocument;

import java.util.List;

@Testcontainers
@SpringBootTest
public class CompanyDocumentRepositoryTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:15-alpine");

    @Autowired
    private CompanyDocumentRepository companyDocumentRepository;

    @Test
    void shouldReturnDocumentWhenFindByCompanyIdGivenValidCompanyId() {
        // Given
        CompanyDocument document = new CompanyDocument();
        document.setDocumentTitle("Sample Document");
        document.setCompanyId("12345-12345");

        CompanyDocument savedDocument = companyDocumentRepository.save(document);

        String companyId = savedDocument.getCompanyId();

        // Then
        List<CompanyDocument> documentList = companyDocumentRepository.findByCompanyId(companyId);

        Assertions.assertThat(documentList).isNotEmpty();
        Assertions.assertThat(documentList.get(0).getId()).isEqualTo(savedDocument.getId());
    }

    @Test
    void shouldReturnEmptyListWhenFindByCompanyIdGivenInvalidCompanyId() {
        // Given
        String companyId = "invalid-id";

        // Then
        List<CompanyDocument> documentList = companyDocumentRepository.findByCompanyId(companyId);

        Assertions.assertThat(documentList).isEmpty();
    }

}
