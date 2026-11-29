package com.example.enterprise.domain.port;

import java.util.List;

public record PageResult<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
    public static <T> PageResult<T> from(org.springframework.data.domain.Page<T> springPage) {
        return new PageResult<>(
                springPage.getContent(),
                springPage.getNumber(),
                springPage.getSize(),
                springPage.getTotalElements(),
                springPage.getTotalPages(),
                springPage.isFirst(),
                springPage.isLast()
        );
    }

    public static <S, T> PageResult<T> from(org.springframework.data.domain.Page<S> springPage,
                                             java.util.function.Function<S, T> mapper) {
        List<T> mapped = springPage.getContent().stream().map(mapper).toList();
        return new PageResult<>(
                mapped,
                springPage.getNumber(),
                springPage.getSize(),
                springPage.getTotalElements(),
                springPage.getTotalPages(),
                springPage.isFirst(),
                springPage.isLast()
        );
    }
}
