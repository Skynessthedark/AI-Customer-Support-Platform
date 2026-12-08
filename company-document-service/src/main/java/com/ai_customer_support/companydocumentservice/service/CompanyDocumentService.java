package com.ai_customer_support.companydocumentservice.service;

import com.ai_customer_support.companydocumentservice.config.property.DocumentLoaderProperties;
import com.ai_customer_support.companydocumentservice.dto.CompanyDocumentInfo;
import com.ai_customer_support.companydocumentservice.dto.CompanyDto;
import com.ai_customer_support.companydocumentservice.dto.PreparedDocumentsForEmbedding;
import com.ai_customer_support.companydocumentservice.exception.CompanyServiceException;
import com.ai_customer_support.companydocumentservice.exception.CompanyServiceNetworkException;
import com.ai_customer_support.companydocumentservice.exception.InvalidDocumentInfoException;
import com.ai_customer_support.companydocumentservice.model.CompanyDocument;
import com.ai_customer_support.companydocumentservice.model.CreationStatus;
import com.ai_customer_support.companydocumentservice.repository.CompanyDocumentRepository;
import com.ai_customer_support.companydocumentservice.service.event.DocumentEmbeddedEventProducer;
import com.ai_customer_support.event.DocumentEmbeddedEvent;
import com.ai_customer_support.util.StringUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class CompanyDocumentService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CompanyDocumentService.class);

    private static final String COMPANY_ID = "companyId";
    private static final String DOCUMENT_TITLE = "documentTitle";
    private static final String COMPANY_AUTHORIZED_PERSON_EMAIL = "companyAuthorizedPersonEmail";
    private static final String COMPANY_DOCUMENT_ID = "companyDocumentId";

    private final VectorStore vectorStore;
    private final DocumentLoaderProperties documentLoaderProperties;
    private final RestService restService;
    private final CompanyDocumentRepository companyDocumentRepository;
    private final DocumentEmbeddedEventProducer documentEmbeddedEventProducer;
    private final DocumentPersistenceService documentPersistenceService;

    public CompanyDocumentService(VectorStore vectorStore, DocumentLoaderProperties documentLoaderProperties,
                                  CompanyDocumentRepository companyDocumentRepository, RestService restService,
                                  DocumentEmbeddedEventProducer documentEmbeddedEventProducer, DocumentPersistenceService documentPersistenceService) {
        this.vectorStore = vectorStore;
        this.documentLoaderProperties = documentLoaderProperties;
        this.companyDocumentRepository = companyDocumentRepository;
        this.restService = restService;
        this.documentEmbeddedEventProducer = documentEmbeddedEventProducer;
        this.documentPersistenceService = documentPersistenceService;
    }

    public boolean uploadDocument(MultipartFile document, CompanyDocumentInfo documentInfo) {
        PreparedDocumentsForEmbedding documentsForEmbedding = null;
        try {
            documentsForEmbedding = prepareDocuments(document, documentInfo);

            documentPersistenceService.changeDocumentStatus(documentsForEmbedding.savedDocumentId(),
                    CreationStatus.PROCESSING);

            TextSplitter splitter = getTextSplitter();
            vectorStore.add(splitter.split(documentsForEmbedding.documents()));

            publishDocumentEmbeddedEvent(documentsForEmbedding.savedDocumentId(),
                    documentInfo, documentsForEmbedding.documents());

            return true;
        } catch (InvalidDocumentInfoException e) {
            LOGGER.error("Invalid document info: ", e);
        } catch (CompanyServiceNetworkException | CompanyServiceException e) {
            LOGGER.error("An error occurred about Company Service. ");
            throw e;
        } catch (Exception e) {
            LOGGER.error("Error occurred while uploading document: ", e);
            setDocumentToFailure(documentsForEmbedding);
        }

        return false;
    }

    private void setDocumentToFailure(PreparedDocumentsForEmbedding documentsForEmbedding) {
        if(documentsForEmbedding != null
                && StringUtil.isStringBlank(documentsForEmbedding.savedDocumentId())){
            documentPersistenceService.changeDocumentStatus(documentsForEmbedding.savedDocumentId(),
                    CreationStatus.FAILED);
        }
    }

    private PreparedDocumentsForEmbedding prepareDocuments(MultipartFile document, CompanyDocumentInfo documentInfo)
            throws InvalidDocumentInfoException {

        CompanyDto company = restService.getCompany(documentInfo.companyId());

        validateDocumentInfo(company, documentInfo);

        CompanyDocument savedDocument = saveAndReturnCompanyDocument(company, documentInfo);

        try{
            TikaDocumentReader reader = new TikaDocumentReader(document.getResource());
            List<Document> documents = reader.get();
            setMetaDataForDocument(documents, documentInfo, savedDocument.getId());
            return new PreparedDocumentsForEmbedding(savedDocument.getId(), documents);
        } catch (RuntimeException e) {
            LOGGER.error("Error occurred while Tika read document.");
            documentPersistenceService.changeDocumentStatus(savedDocument.getId(),
                    CreationStatus.FAILED);
            throw e;
        }
    }

    private CompanyDocument saveAndReturnCompanyDocument(CompanyDto company, CompanyDocumentInfo documentInfo) {
        CompanyDocument companyDocument = new CompanyDocument();
        companyDocument.setCompanyId(company.id());
        companyDocument.setDocumentTitle(documentInfo.documentTitle());
        return companyDocumentRepository.save(companyDocument);
    }

    private void validateDocumentInfo(CompanyDto company, CompanyDocumentInfo documentInfo)
            throws InvalidDocumentInfoException {
        if (company == null || company.id() == null) {
            throw new InvalidDocumentInfoException("Company with ID " + documentInfo.companyId() + " does not exist.");
        }

        if (!company.authorizedPersonEmail().equals(documentInfo.companyAuthorizedPersonEmail())) {
            throw new InvalidDocumentInfoException(
                    "The provided email does not match the authorized person for the specified company.");
        }
    }

    private TextSplitter getTextSplitter() {
        return TokenTextSplitter.builder()
                .withChunkSize(documentLoaderProperties.getChunkSize())
                .withMinChunkSizeChars(documentLoaderProperties.getMinChunkSizeChars())
                .withMaxNumChunks(documentLoaderProperties.getChunkMaxNum())
                .build();
    }

    private void setMetaDataForDocument(List<Document> documents, CompanyDocumentInfo documentInfo,
            String companyDocumentId) {
        for (Document doc : documents) {
            doc.getMetadata().put(COMPANY_ID, documentInfo.companyId());
            doc.getMetadata().put(COMPANY_DOCUMENT_ID, companyDocumentId);
            doc.getMetadata().put(DOCUMENT_TITLE, documentInfo.documentTitle());
            doc.getMetadata().put(COMPANY_AUTHORIZED_PERSON_EMAIL, documentInfo.companyAuthorizedPersonEmail());
        }
    }

    private void publishDocumentEmbeddedEvent(String savedDocumentId, CompanyDocumentInfo documentInfo, List<Document> documents) {
        if(documents == null || documents.isEmpty()
                || StringUtil.isStringBlank(savedDocumentId)) {
            LOGGER.warn("No documents found to publish event for Company [{}]", documentInfo.companyId());
            return;
        }

        DocumentEmbeddedEvent event = DocumentEmbeddedEvent.create(
                documentInfo.companyId(),
                savedDocumentId,
                documentInfo.documentTitle());

        documentEmbeddedEventProducer.publish(event).whenComplete((result, ex) -> {
            if (ex != null){
                LOGGER.error("Message couldn't send to Kafka: Document ID [{}]", event.documentId(), ex);
                documentPersistenceService.changeDocumentStatus(savedDocumentId, CreationStatus.FAILED);
            }
        });
    }
}
