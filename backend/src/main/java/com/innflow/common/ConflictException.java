package com.innflow.common;

import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

/**
 * 房态冲突异常：同一间房在同一日期段被重复预订，或与封房维护期冲突。
 * HTTP 409，conflicts 中携带冲突明细，供前端高亮提示。
 */
public class ConflictException extends ApiException {

    private final List<Map<String, Object>> conflicts;

    public ConflictException(String message, List<Map<String, Object>> conflicts) {
        super(HttpStatus.CONFLICT, message);
        this.conflicts = conflicts;
    }

    public List<Map<String, Object>> getConflicts() {
        return conflicts;
    }
}
