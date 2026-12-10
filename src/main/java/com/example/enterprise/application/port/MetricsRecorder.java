package com.example.enterprise.application.port;

public interface MetricsRecorder {
    void recordCreate();
    void recordUpdate();
    void recordDelete();
}
