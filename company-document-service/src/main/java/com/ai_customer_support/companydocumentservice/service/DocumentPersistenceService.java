package com.ai_customer_support.companydocumentservice.service;

import com.ai_customer_support.companydocumentservice.model.CompanyDocument;
import com.ai_customer_support.companydocumentservice.model.CreationStatus;
import com.ai_customer_support.companydocumentservice.repository.CompanyDocumentRepository;
import com.ai_customer_support.util.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class DocumentPersistenceService {
    private static final Logger LOGGER = LoggerFactory.getLogger(DocumentPersistenceService.class);

    private final CompanyDocumentRepository companyDocumentRepository;

    public DocumentPersistenceService(CompanyDocumentRepository companyDocumentRepository) {
        this.companyDocumentRepository = companyDocumentRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void changeDocumentStatus(String documentId, CreationStatus nextStatus) {
        if(StringUtil.isStringBlank(documentId) || nextStatus == null) {
            LOGGER.error("Document ID and creation status cannot be null.");
            throw new IllegalArgumentException("Document ID and creation status cannot be null.");
        }

        Optional<CompanyDocument> document = companyDocumentRepository.findById(documentId);
        if(document.isEmpty()) {
            LOGGER.error("Document with ID [{}] does not exist.", documentId);
            throw new IllegalArgumentException("Document with ID [" + documentId + "] does not exist.");
        }
        CompanyDocument companyDocument = document.get();
        CreationStatus prevStatus = companyDocument.getCreationStatus();
        companyDocument.setCreationStatus(nextStatus);
        companyDocumentRepository.save(companyDocument);
        LOGGER.info("Document with ID [{}] has been changed to {} from {}.", documentId, nextStatus, prevStatus);
    }
}
