package com.innflow.exception;

import java.util.List;
import java.util.Map;

public class ConflictException extends RuntimeException {

    private final List<Map<String, Object>> conflicts;

    public ConflictException(String message, List<Map<String, Object>> conflicts) {
        super(message);
        this.conflicts = conflicts;
    }

    public List<Map<String, Object>> getConflicts() {
        return conflicts;
    }
}
