package com.vertyll.freshly;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.oas.models.media.Schema;
import tools.jackson.databind.type.TypeFactory;

/**
 * Lists the values of an enumeration that may grow as {@code examples}, and says so in the words of the Zalando
 * guidelines: {@code enum} would promise a client that the list is closed.
 */
final class OpenEnumerations implements ModelConverter {

    private static final String MAY_GROW = "Extensible enum.";

    private final Set<Class<? extends Enum<?>>> open;

    OpenEnumerations(Set<Class<? extends Enum<?>>> open) {
        this.open = Set.copyOf(open);
    }

    @Override
    public @Nullable Schema<?> resolve(
        AnnotatedType type,
        ModelConverterContext context,
        Iterator<ModelConverter> chain
    ) {
        Schema<?> schema = chain.hasNext() ? chain.next().resolve(type, context, chain) : null;
        if (schema != null && schema.getEnum() != null && isOpen(type)) {
            openUp(schema);
        }
        return schema;
    }

    private boolean isOpen(AnnotatedType type) {
        return open.contains(TypeFactory.createDefaultInstance().constructType(type.getType()).getRawClass());
    }

    private static <T> void openUp(Schema<T> schema) {
        String description = schema.getDescription();
        schema.setExamples(new ArrayList<>(schema.getEnum()));
        schema.setEnum(null);
        schema.setDescription(description == null ? MAY_GROW : MAY_GROW + " " + description);
    }
}
