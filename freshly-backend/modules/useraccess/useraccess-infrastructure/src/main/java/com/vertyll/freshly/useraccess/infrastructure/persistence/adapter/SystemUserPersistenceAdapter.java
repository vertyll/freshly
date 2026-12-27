package com.vertyll.freshly.useraccess.infrastructure.persistence.adapter;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import com.vertyll.freshly.infra.mongo.Keysets;
import com.vertyll.freshly.lang.page.PageRequest;
import com.vertyll.freshly.lang.page.PageResult;
import com.vertyll.freshly.useraccess.domain.model.SystemUser;
import com.vertyll.freshly.useraccess.domain.repository.SystemUserRepository;
import com.vertyll.freshly.useraccess.infrastructure.persistence.document.SystemUserDocument;
import com.vertyll.freshly.useraccess.infrastructure.persistence.repository.SpringDataSystemUserRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class SystemUserPersistenceAdapter implements SystemUserRepository {
    private static final String ID = "keycloakUserId";
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.ASC, ID);

    private final SpringDataSystemUserRepository repository;

    @Override
    public SystemUser save(SystemUser user) {
        return toDomain(repository.save(toDocument(user)));
    }

    @Override
    public Optional<SystemUser> findByKeycloakUserId(UUID keycloakUserId) {
        return repository.findById(keycloakUserId).map(SystemUserPersistenceAdapter::toDomain);
    }

    @Override
    public boolean existsByKeycloakUserId(UUID keycloakUserId) {
        return repository.existsById(keycloakUserId);
    }

    @Override
    public List<SystemUser> findAll() {
        return repository.findAll(DEFAULT_SORT).stream().map(SystemUserPersistenceAdapter::toDomain).toList();
    }

    @Override
    public PageResult<SystemUser> findAll(PageRequest pageRequest) {
        return PageResult
            .<SystemUserDocument>read(
                pageRequest,
                repository.count(),
                document -> Map.of(ID, document.keycloakUserId()),
                (from, limit) -> repository.findAllBy(Keysets.positionOf(from), Limit.of(limit), DEFAULT_SORT)
                    .getContent()
            )
            .map(SystemUserPersistenceAdapter::toDomain);
    }

    @Override
    public void delete(UUID keycloakUserId) {
        repository.deleteById(keycloakUserId);
    }

    private static SystemUserDocument toDocument(SystemUser user) {
        return new SystemUserDocument(user.keycloakUserId(), user.isActive(), user.roles(), user.version());
    }

    private static SystemUser toDomain(SystemUserDocument document) {
        return SystemUser
            .reconstitute(document.keycloakUserId(), document.active(), document.roles(), document.version());
    }
}
