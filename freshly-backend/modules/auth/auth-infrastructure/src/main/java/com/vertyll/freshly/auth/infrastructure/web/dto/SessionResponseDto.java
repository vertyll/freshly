package com.vertyll.freshly.auth.infrastructure.web.dto;

import java.util.Set;
import java.util.UUID;

import com.vertyll.freshly.auth.domain.model.SignedInUser;

public record SessionResponseDto(User user, Set<String> roles) {
    public static SessionResponseDto from(SignedInUser user) {
        return new SessionResponseDto(new User(user.subject(), user.email()), user.roles());
    }

    public record User(UUID id, String email) {
    }
}
