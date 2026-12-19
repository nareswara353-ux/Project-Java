package com.example.enterprise.domain.port;

import java.util.List;

public record CursorPageResult<T>(
        List<T> content,
        String nextCursor,
        boolean hasMore,
        int size
) {}
