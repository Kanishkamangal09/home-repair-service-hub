package edu.sst.homerepairservicehub.dto;

import java.util.List;

/**
 * One page of CustomerProfileResponse results.
 *
 * @param content       the records on this page
 * @param page          zero-based page index that was requested
 * @param size          page size that was requested
 * @param totalElements number of matching records across all pages
 * @param totalPages    number of pages (0 when nothing matches)
 * @param first         true on the first page, and when nothing matches
 * @param last          true on the last page, past the last page, and when nothing matches
 */
public record CustomerProfilePageResponse(
        List<CustomerProfileResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
