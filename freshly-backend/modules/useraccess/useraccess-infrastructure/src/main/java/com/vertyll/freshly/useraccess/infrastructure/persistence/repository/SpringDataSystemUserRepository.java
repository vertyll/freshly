package com.vertyll.freshly.useraccess.infrastructure.persistence.repository;

import java.util.UUID;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Window;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.vertyll.freshly.useraccess.infrastructure.persistence.document.SystemUserDocument;

public interface SpringDataSystemUserRepository extends MongoRepository<SystemUserDocument, UUID> {
    Window<SystemUserDocument> findAllBy(ScrollPosition position, Limit limit, Sort sort);
}
