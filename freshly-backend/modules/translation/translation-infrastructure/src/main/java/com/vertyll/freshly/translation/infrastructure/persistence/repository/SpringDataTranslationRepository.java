package com.vertyll.freshly.translation.infrastructure.persistence.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.vertyll.freshly.translation.infrastructure.persistence.document.TranslationKeyDocument;

public interface SpringDataTranslationRepository extends MongoRepository<TranslationKeyDocument, String> {
    List<TranslationKeyDocument> findByContext(String context);

    List<TranslationKeyDocument> findByDeclaredFalseOrderByKeyAsc();
}
