package com.vertyll.freshly.lang.page;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PagingTest {
    @Test
    void aRequestForANegativeOffsetIsRefused() {
        assertThatThrownBy(() -> new PageRequest(-1, 10)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aRequestForNoEntriesIsRefused() {
        assertThatThrownBy(() -> new PageRequest(0, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aHundredEntriesAreTheMostThatCanBeAskedFor() {
        assertThat(new PageRequest(0, 100).limit()).isEqualTo(100);
        assertThatThrownBy(() -> new PageRequest(0, 101)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aResultCannotHaveANegativeOffsetOrTotalOrNoLimit() {
        assertThatThrownBy(() -> new PageResult<>(List.of(), -1, 10, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PageResult<>(List.of(), 0, 0, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PageResult<>(List.of(), 0, 10, -1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aResultDoesNotFollowTheListItCameFrom() {
        List<String> content = new ArrayList<>(List.of("a"));
        PageResult<String> result = new PageResult<>(content, 0, 10, 1);

        content.add("b");

        assertThat(result.content()).containsExactly("a");
    }

    @Test
    void anEmptyResultKeepsWhatItWasAskedFor() {
        PageResult<String> result = PageResult.empty(new PageRequest(3, 20));

        assertThat(result.content()).isEmpty();
        assertThat(result.offset()).isEqualTo(3);
        assertThat(result.limit()).isEqualTo(20);
        assertThat(result.totalElements()).isZero();
    }

    @Test
    void mappingAResultKeepsItsCounts() {
        PageResult<Integer> mapped = new PageResult<>(List.of("abc"), 2, 10, 21).map(String::length);

        assertThat(mapped.content()).containsExactly(3);
        assertThat(mapped.offset()).isEqualTo(2);
        assertThat(mapped.totalElements()).isEqualTo(21);
    }

    @Test
    void aResponseCarriesTheCountsOfItsResult() {
        PagedResponse<String> response = PagedResponse.from(new PageResult<>(List.of("a"), 1, 2, 3));

        assertThat(response.items()).containsExactly("a");
        assertThat(response.pagination()).isEqualTo(new PaginationMeta(3, 1, 2));
    }

    @Test
    void aResponseCanBeBuiltFromTheRequest() {
        PagedResponse<String> response = PagedResponse.of(List.of("a"), new PageRequest(0, 2), 3);

        assertThat(response.pagination()).isEqualTo(new PaginationMeta(3, 0, 2));
    }

    @Test
    void anEmptyResponseCountsNothing() {
        PagedResponse<String> response = PagedResponse.empty(new PageRequest(0, 10));

        assertThat(response.items()).isEmpty();
        assertThat(response.pagination().total()).isZero();
    }

    @Test
    void mappingAResponseKeepsItsMetadata() {
        PagedResponse<Integer> mapped = PagedResponse.of(List.of("abc"), new PageRequest(0, 2), 3).map(String::length);

        assertThat(mapped.items()).containsExactly(3);
        assertThat(mapped.pagination().total()).isEqualTo(3);
    }
}
