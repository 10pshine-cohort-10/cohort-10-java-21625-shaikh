package com.tenpearls.contactmanagement.common.response;

import java.util.List;
import org.springframework.data.domain.Page;

/**
 * One page of results as the API returns it. Spring's own Page object is not sent directly,
 * so the JSON stays small and stable. Pages are numbered from 0.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}