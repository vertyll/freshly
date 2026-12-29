package com.vertyll.freshly.translation.domain.model;

/** What an administrator looks for in the catalog. */
public enum TranslationStatus {
    /** Without a text, so readers see the key. */
    MISSING,
    /** Worded differently from the default. */
    OVERRIDDEN,
    /** Worded differently from a default that has changed since. */
    OUTDATED
}
