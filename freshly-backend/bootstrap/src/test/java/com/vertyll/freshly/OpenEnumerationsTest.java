package com.vertyll.freshly;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.media.Schema;

import static java.util.Objects.requireNonNull;

import static org.assertj.core.api.Assertions.assertThat;

class OpenEnumerationsTest {

    private final Map<String, Schema> properties = described();

    private enum Kind {
        TASK,
        BUG
    }

    private enum State {
        OPEN,
        DONE
    }

    private record Task(Kind kind, List<Kind> kinds, State state) {
    }

    @Test
    void anOpenEnumerationListsItsValuesAsExamplesAndSaysThereMayBeMore() {
        assertThat(List.of(property("kind"), property("kinds").getItems())).allSatisfy(kind -> {
            assertThat(kind.getEnum()).isNull();
            assertThat(kind.getExamples()).isEqualTo(List.of("TASK", "BUG"));
            assertThat(kind.getDescription()).isEqualTo("Extensible enum.");
        });
    }

    @Test
    void anyOtherEnumerationStaysClosed() {
        assertThat(property("state").getEnum()).isEqualTo(List.of("OPEN", "DONE"));
        assertThat(property("state").getExamples()).isNull();
    }

    private Schema<?> property(String name) {
        return requireNonNull(properties.get(name));
    }

    private static Map<String, Schema> described() {
        ModelConverters converters = new ModelConverters(true);
        converters.addConverter(new OpenEnumerations(Set.of(Kind.class)));
        return converters.resolveAsResolvedSchema(new AnnotatedType(Task.class)).schema.getProperties();
    }
}
