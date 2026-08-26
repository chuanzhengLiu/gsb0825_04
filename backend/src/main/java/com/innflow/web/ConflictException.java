package com.innflow.web;

/** 业务校验/冲突异常，映射为 HTTP 409。 */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
