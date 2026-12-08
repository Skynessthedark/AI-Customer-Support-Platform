package com.ai_customer_support.companydocumentservice.dto;

import org.springframework.ai.document.Document;

import java.util.List;

public record PreparedDocumentsForEmbedding(String savedDocumentId, List<Document> documents) {
}
