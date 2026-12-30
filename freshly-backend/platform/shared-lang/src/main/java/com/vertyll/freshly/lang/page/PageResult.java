package com.vertyll.freshly.lang.page;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.LongSupplier;

import org.jspecify.annotations.Nullable;

import static java.util.Objects.requireNonNull;

/**
 * One page as a <em>repository</em> hands it back.
 *
 * <p>
 * Paired with {@link PagedResponse}, which is what a query use case returns. The split
 * is deliberate: this one holds domain models and has whatever shape paging needs, that
 * one holds DTOs and has the shape the API promises. Collapsing them would make the
 * storage adapter's convenience into the client's contract.
 *
 * <p>
 * So this type should not appear above a repository port. {@code PagedResponse.from}
 * is the crossing point, and the only place both are named.
 *
 * @param <T> a domain model
 * @param totalElements how many entries the whole list has, or {@code null} when the request does not ask for it
 * @param self where this page starts
 * @param prev where the page before it starts, or {@code null} when this is the first
 * @param next where the page after it starts, or {@code null} when this is the last
 */
public record PageResult<T>(
    List<T> content,
    @Nullable Long totalElements,
    PageCursor self,
    @Nullable PageCursor prev,
    @Nullable PageCursor next
) {
    private static final String CONTENT_CANNOT_BE_NULL = "Content cannot be null";
    private static final String TOTAL_NEGATIVE = "Total elements must not be negative";

    public PageResult {
        content = List.copyOf(requireNonNull(content, CONTENT_CANNOT_BE_NULL));
        if (totalElements != null && totalElements < 0) {
            throw new IllegalArgumentException(TOTAL_NEGATIVE);
        }
    }

    /** Reads the entries nearest to a place in the list, so many at the most, in the order of the list. */
    @FunctionalInterface
    public interface Reader<T> {
        List<T> read(PageCursor from, int limit);
    }

    /**
     * Reads a page of a list.
     *
     * @param count counts the entries of the whole list; asked only when it has to be, as that reads all of them
     * @param keysOf the values of the fields the list is sorted by, which together belong to one entry only
     */
    public static <T> PageResult<T> read(
        PageRequest request,
        LongSupplier count,
        Function<T, Map<String, Object>> keysOf,
        Reader<T> reader
    ) {
        PageCursor from = request.from();
        if (from.equals(PageCursor.LAST)) {
            return last(request, count.getAsLong(), keysOf, reader);
        }
        Long total = request.counted() ? count.getAsLong() : null;
        int limit = request.limit();
        // One more than the page holds says whether the list goes on.
        List<T> read = reader.read(from, limit + 1);
        boolean more = read.size() > limit;
        if (!from.backward()) {
            return forward(from, total, more ? read.subList(0, limit) : read, more, keysOf);
        }
        if (read.size() < limit) {
            // Fewer than fit are left before the entry, so the page is filled from the start of the list.
            return read(new PageRequest(PageCursor.FIRST, limit, request.counted()), count, keysOf, reader);
        }
        List<T> page = more ? read.subList(1, read.size()) : read;
        return new PageResult<>(page, total, from, more ? before(page, keysOf) : null, after(page, keysOf));
    }

    /**
     * A page of a list that is held whole, in the order of a text that belongs to one entry only.
     *
     * @param field the name of that text in the cursor
     */
    public static <T> PageResult<T> of(List<T> list, PageRequest request, String field, Function<T, String> textOf) {
        List<T> sorted = list.stream().sorted(Comparator.comparing(textOf)).toList();
        return read(request, sorted::size, entry -> Map.of(field, textOf.apply(entry)), (from, limit) -> {
            Object text = from.keys().get(field);
            List<T> found = sorted.stream()
                .filter(entry -> text == null || isBeyond(from, textOf.apply(entry).compareTo(text.toString())))
                .toList();
            int size = found.size();
            return from.backward() ? found.subList(Math.max(0, size - limit), size)
                    : found.subList(0, Math.min(size, limit));
        });
    }

    /**
     * Maps the content while keeping the paging metadata, so an adapter can turn a
     * page of domain models into a page of DTOs without restating where it stands.
     */
    public <R> PageResult<R> map(Function<? super T, ? extends R> mapper) {
        return new PageResult<>(content.stream().<R>map(mapper).toList(), totalElements, self, prev, next);
    }

    private static <T> PageResult<T> last(
        PageRequest request,
        long total,
        Function<T, Map<String, Object>> keysOf,
        Reader<T> reader
    ) {
        int limit = remaining(total, request.limit());
        List<T> read = reader.read(PageCursor.LAST, limit + 1);
        boolean more = read.size() > limit;
        List<T> page = more ? read.subList(1, read.size()) : read;
        return new PageResult<>(
            page,
            request.counted() ? total : null,
            PageCursor.LAST,
            more ? before(page, keysOf) : null,
            null
        );
    }

    private static <T> PageResult<T> forward(
        PageCursor from,
        @Nullable Long total,
        List<T> page,
        boolean more,
        Function<T, Map<String, Object>> keysOf
    ) {
        PageCursor next = more ? after(page, keysOf) : null;
        if (from.equals(PageCursor.FIRST)) {
            return new PageResult<>(page, total, from, null, next);
        }
        // All the entries after that place may be gone by now; the page before is then the last there is.
        PageCursor prev = page.isEmpty() ? PageCursor.LAST : before(page, keysOf);
        return new PageResult<>(page, total, from, prev, next);
    }

    /** As many as remain for the last page after the full ones, so that the number of pages is right. */
    private static int remaining(long total, int limit) {
        int remainder = Math.toIntExact(total % limit);
        return remainder == 0 ? limit : remainder;
    }

    private static boolean isBeyond(PageCursor from, int comparison) {
        return from.backward() ? comparison < 0 : comparison > 0;
    }

    private static <T> PageCursor before(List<T> page, Function<T, Map<String, Object>> keysOf) {
        return PageCursor.before(keysOf.apply(page.getFirst()));
    }

    private static <T> PageCursor after(List<T> page, Function<T, Map<String, Object>> keysOf) {
        return PageCursor.after(keysOf.apply(page.getLast()));
    }
}
