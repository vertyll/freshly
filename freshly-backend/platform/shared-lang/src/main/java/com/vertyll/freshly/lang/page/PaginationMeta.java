package com.vertyll.freshly.lang.page;

/**
 * Where a page sits in the whole result, nested under its own member rather than flattened
 * beside the items.
 *
 * <p>
 * The nesting is the point. Flattened, a response mixes the resources with facts about
 * the query, and a client reading the body has to know which top-level keys are which. With
 * {@code items} and {@code pagination} as siblings, that question does not arise, and a
 * metadata field added later cannot collide with anything.
 *
 * @param total how many entries there are in all
 * @param offset how many of them were skipped
 * @param limit how many were asked for at most
 */
public record PaginationMeta(long total, int offset, int limit) {
}
