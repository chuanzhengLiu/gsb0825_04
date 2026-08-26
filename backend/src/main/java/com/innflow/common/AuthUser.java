package com.innflow.common;

public record AuthUser(Long id, String username, String realName, String role) {

    public boolean isManager() {
        return "MANAGER".equals(role);
    }

    public boolean isCleaner() {
        return "CLEANER".equals(role);
    }
}
