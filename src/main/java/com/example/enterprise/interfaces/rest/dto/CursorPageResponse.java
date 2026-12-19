package com.example.enterprise.interfaces.rest.dto;

import com.example.enterprise.domain.port.CursorPageResult;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

public record CursorPageResponse<T>(
        List<T> content,
        String nextCursor,
        boolean hasMore,
        int size
) {
    public static <S, T> CursorPageResponse<T> from(CursorPageResult<S> result, Function<S, T> mapper) {
        List<T> mapped = result.content().stream().map(mapper).collect(Collectors.toList());
        return new CursorPageResponse<>(mapped, result.nextCursor(), result.hasMore(), result.size());
    }
}
