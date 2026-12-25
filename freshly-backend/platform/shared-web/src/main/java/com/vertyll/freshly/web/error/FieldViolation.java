package com.vertyll.freshly.web.error;

import java.util.Map;

/**
 * One rejected field, carrying a key rather than a sentence.
 *
 * <p>
 * Each violation names a key the same way a {@code DomainException} does, so the whole
 * API is consistent: a client looks {@code code} up in the catalogue it holds and shows the
 * reader the text it finds there.
 *
 * <p>
 * Answering with Hibernate Validator's own default — {@code "size must be between 3 and
 * 50"} — would give a string that is English regardless of {@code Accept-Language}, is not
 * in the translation store so nobody can edit it, and that a client cannot branch on
 * without matching prose.
 *
 * @param params the constraint's own arguments — {@code min}, {@code max}, {@code pattern}.
 *     A translation interpolates them rather than hard-coding the numbers into the text.
 */
public record FieldViolation(String field, String code, Map<String, Object> params) {

    public FieldViolation {
        params = Map.copyOf(params);
    }
}
