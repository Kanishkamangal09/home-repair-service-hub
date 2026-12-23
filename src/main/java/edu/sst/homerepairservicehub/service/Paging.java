package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.function.Function;

/**
 * Runs the paged repository queries for both services. Every page is sorted by generated ID,
 * ascending, so results come back in the same order on every call.
 */
final class Paging {

    static final int MAX_SIZE = 100;

    private Paging() {
    }

    /**
     * @param page  zero-based page index
     * @param size  page size
     * @param query the repository call to run, e.g. {@code pageable -> repository.findAll(pageable)}
     */
    static <T> Page<T> fetch(int page, int size, Function<Pageable, Page<T>> query) {
        // The controller already checks these; this guards any other caller of the service.
        if (page < 0) {
            throw new InvalidRequestException("page", "must be greater than or equal to 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidRequestException("size", "must be between 1 and " + MAX_SIZE);
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));

        // The database query takes the row offset (page * size) as an int. A page so far out that
        // the offset does not fit can never hold rows, so fetch only the totals and return it empty.
        if (pageable.getOffset() > Integer.MAX_VALUE) {
            long total = query.apply(PageRequest.of(0, size, pageable.getSort())).getTotalElements();
            return new PageImpl<>(List.of(), pageable, total);
        }
        return query.apply(pageable);
    }
}
