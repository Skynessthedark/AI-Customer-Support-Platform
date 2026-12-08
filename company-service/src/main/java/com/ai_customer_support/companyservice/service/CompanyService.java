package com.ai_customer_support.companyservice.service;

import com.ai_customer_support.companyservice.service.event.KnowledgeVersionUpdatedProducer;
import com.ai_customer_support.event.DocumentEmbeddedEvent;
import com.ai_customer_support.event.KnowledgeVersionUpdatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.ai_customer_support.companyservice.dto.CompanyDto;
import com.ai_customer_support.companyservice.exception.CompanyNotFoundException;
import com.ai_customer_support.companyservice.model.Company;
import com.ai_customer_support.companyservice.repository.CompanyRepository;

@Service 
public class CompanyService {

    private final static Logger LOGGER = LoggerFactory.getLogger(CompanyService.class);
    private final CompanyRepository companyRepository;
    private final KnowledgeVersionUpdatedProducer knowledgeVersionUpdatedProducer;

    public CompanyService(CompanyRepository companyRepository, KnowledgeVersionUpdatedProducer knowledgeVersionUpdatedProducer) {
        this.companyRepository = companyRepository;
        this.knowledgeVersionUpdatedProducer = knowledgeVersionUpdatedProducer;
    }

    public boolean isCompanyExists(String companyId) {
        return companyRepository.existsById(companyId);
    }

    public Company getCompanyModel(String companyId) {
        return companyRepository.findById(companyId)
            .orElseThrow(() -> new CompanyNotFoundException("Company with ID " + companyId + " does not exist."));
    }

    public CompanyDto getCompanyByAuthorizedPersonEmail(String email) {
        Company company = companyRepository.findByAuthorizedPersonEmail(email)
                .orElseThrow(() -> new CompanyNotFoundException(
                        "Company with authorized person email " + email + " does not exist."));
        return prepareDtoForCompany(company);
    }

    public void increaseKnowledgeVersionAfterDocumentEmbedding(DocumentEmbeddedEvent event) {
        Company company = getCompanyModel(event.companyId());
        int oldVersion = company.getKnowledgeVersion();

        increaseVersionAndSaveCompany(company);

        KnowledgeVersionUpdatedEvent  knowledgeVersionUpdatedEvent = KnowledgeVersionUpdatedEvent
                .create(event.companyId(), event.documentId(),
                        oldVersion, company.getKnowledgeVersion());
        knowledgeVersionUpdatedProducer.publish(knowledgeVersionUpdatedEvent);
    }

    public CompanyDto increaseAndUpdateKnowledgeVersion(String companyId){
        Company company = getCompanyModel(companyId);
        increaseVersionAndSaveCompany(company);
        return prepareDtoForCompany(company);
    }

    private void increaseVersionAndSaveCompany(Company company){
        int oldVersion = company.getKnowledgeVersion();
        company.increaseKnowledgeVersion();
        companyRepository.save(company);

        LOGGER.info("Knowledge version of Company [{}] updated from {} to {}.",
                company.getId(), oldVersion, company.getKnowledgeVersion());
    }

    public CompanyDto getCompany(String companyId){
        Company company = getCompanyModel(companyId);
        return prepareDtoForCompany(company);
    }

    private CompanyDto prepareDtoForCompany(Company company){
        return new CompanyDto(company.getId(),
                company.getName(),
                company.getAuthorizedPersonEmail(),
                company.getAuthorizedPersonName(),
                company.getAuthorizedPersonPhone(),
                company.getKnowledgeVersion(),
                company.getCreatedAt(),
                company.getUpdatedAt());
    }
}
