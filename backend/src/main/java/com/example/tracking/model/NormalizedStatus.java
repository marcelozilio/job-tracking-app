package com.example.tracking.model;

public enum NormalizedStatus {

    SUCCESS,
    ERROR,
    RUNNING,
    STOPPED,
    ABANDONED,
    UNKNOWN,
    NO_EXECUTION;

    public static NormalizedStatus fromBatchStatus(String batchStatus) {
        if (batchStatus == null || batchStatus.isBlank()) {
            return UNKNOWN;
        }
        return switch (batchStatus.toUpperCase().trim()) {
            case "COMPLETED"           -> SUCCESS;
            case "FAILED"              -> ERROR;
            case "STARTED",
                 "STARTING",
                 "STOPPING"            -> RUNNING;
            case "STOPPED"             -> STOPPED;
            case "ABANDONED"           -> ABANDONED;
            default                    -> UNKNOWN;
        };
    }
}
