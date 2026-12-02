package com.dobby.global.common;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Page 를 그대로 JSON 으로 내보내면 구조가 불안정해서, 필요한 값만 담는 공통 응답 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext
) {
    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext()
        );
    }
}
