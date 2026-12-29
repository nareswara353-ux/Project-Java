package com.example.enterprise.infrastructure.security;

import io.github.bucket4j.Bucket;

public interface BucketProvider {
    Bucket resolveBucket(String key);
}
