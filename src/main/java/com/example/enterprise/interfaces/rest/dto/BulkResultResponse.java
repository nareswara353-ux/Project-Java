package com.example.enterprise.interfaces.rest.dto;

import java.util.List;

public record BulkResultResponse<T>(
        int succeeded,
        int failed,
        int total,
        List<ItemResult<T>> results
) {
    public record ItemResult<T>(
            String id,
            boolean success,
            T result,
            String error
    ) {}

    public static <T> BulkResultResponse<T> from(List<ItemResult<T>> results) {
        int succeeded = (int) results.stream().filter(ItemResult::success).count();
        int failed = results.size() - succeeded;
        return new BulkResultResponse<>(succeeded, failed, results.size(), results);
    }
}
