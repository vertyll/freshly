package com.vertyll.freshly.lang.page;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PagingTest {
    private static final int LIMIT = 3;

    private final List<String> list = new ArrayList<>(List.of("a", "b", "c", "d", "e", "f", "g"));

    @Test
    void aLimitThatIsNotPositiveOrTooLargeIsRefused() {
        assertThatThrownBy(() -> PageRequest.first(0)).isInstanceOf(IllegalArgumentException.class);
        assertThat(PageRequest.first(100).limit()).isEqualTo(100);
        assertThatThrownBy(() -> PageRequest.first(101)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aNegativeTotalIsRefused() {
        assertThatThrownBy(() -> new PageResult<>(List.of(), -1L, PageCursor.FIRST, null, null))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void thePagesLeadToTheEndAndBack() {
        PageResult<String> first = page(PageCursor.FIRST);
        PageResult<String> second = page(first.next());
        PageResult<String> third = page(second.next());

        assertThat(first.content()).containsExactly("a", "b", "c");
        assertThat(first.prev()).isNull();
        assertThat(second.content()).containsExactly("d", "e", "f");
        assertThat(third.content()).containsExactly("g");
        assertThat(third.next()).isNull();
        assertThat(page(third.prev()).content()).containsExactly("d", "e", "f");
        assertThat(page(second.prev()).content()).isEqualTo(first.content());
        assertThat(page(second.prev()).prev()).isNull();
    }

    @Test
    void theLastPageHoldsWhatRemains() {
        PageResult<String> last = page(PageCursor.LAST);

        assertThat(last.content()).containsExactly("g");
        assertThat(last.next()).isNull();
        assertThat(page(last.prev()).content()).containsExactly("d", "e", "f");

        list.removeLast();
        assertThat(page(PageCursor.LAST).content()).containsExactly("d", "e", "f");
    }

    @Test
    void nothingRepeatsWhenAnEntryIsAddedBefore() {
        PageCursor next = page(PageCursor.FIRST).next();
        list.addFirst("0");

        assertThat(page(next).content()).containsExactly("d", "e", "f");
    }

    @Test
    void aPageBeforeWithTooFewEntriesIsFilledFromTheStart() {
        PageCursor prev = page(page(PageCursor.FIRST).next()).prev();
        list.remove("a");

        PageResult<String> page = page(prev);
        assertThat(page.content()).containsExactly("b", "c", "d");
        assertThat(page.prev()).isNull();
    }

    @Test
    void aPageWhoseEntriesAreGoneLeadsBackToTheLast() {
        PageCursor next = page(page(PageCursor.FIRST).next()).next();
        list.remove("g");

        PageResult<String> page = page(next);
        assertThat(page.content()).isEmpty();
        assertThat(page(page.prev()).content()).containsExactly("d", "e", "f");
    }

    @Test
    void anEmptyListHasOnePage() {
        list.clear();

        for (PageCursor end : List.of(PageCursor.FIRST, PageCursor.LAST)) {
            PageResult<String> page = page(end);
            assertThat(page.content()).isEmpty();
            assertThat(page.prev()).isNull();
            assertThat(page.next()).isNull();
        }
    }

    @Test
    void theEntriesAreCountedOnlyForWhoAsksOrToFindTheLastPage() {
        AtomicInteger counts = new AtomicInteger();
        LongSupplier count = () -> {
            counts.incrementAndGet();
            return list.size();
        };
        PageResult.Reader<String> none = (_, _) -> List.of();

        PageResult<String> first = PageResult
            .read(new PageRequest(PageCursor.FIRST, LIMIT, false), count, text -> Map.of("text", text), none);
        assertThat(first.totalElements()).isNull();
        assertThat(counts).hasValue(0);

        PageResult.read(new PageRequest(PageCursor.LAST, LIMIT, false), count, text -> Map.of("text", text), none);
        assertThat(counts).hasValue(1);
    }

    @Test
    void theAnswerKeepsWhereThePageStands() {
        PageResult<String> second = page(page(PageCursor.FIRST).next());

        PagedResponse<Integer> response = PagedResponse.from(second).map(String::length);

        assertThat(response.items()).containsExactly(1, 1, 1);
        assertThat(response.total()).isEqualTo(7);
        assertThat(response.self()).isEqualTo(second.self());
        assertThat(response.first()).isEqualTo(PageCursor.FIRST);
        assertThat(response.prev()).isEqualTo(second.prev());
        assertThat(response.next()).isEqualTo(second.next());
        assertThat(response.last()).isEqualTo(PageCursor.LAST);
    }

    private PageResult<String> page(@Nullable PageCursor from) {
        if (from == null) {
            throw new AssertionError("There is no such page");
        }
        return PageResult.of(list, new PageRequest(from, LIMIT, true), "text", text -> text);
    }
}
