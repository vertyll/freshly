package com.vertyll.freshly.useraccess.infrastructure.web.dto;

import jakarta.validation.constraints.NotNull;

/** What changes in a user, as a JSON Merge Patch. */
public record UpdateUserRequestDto(@NotNull Boolean active) {
}
