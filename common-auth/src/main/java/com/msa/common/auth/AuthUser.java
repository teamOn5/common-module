package com.msa.common.auth;

import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

import com.msa.common.core.type.UserRole;

public record AuthUser(UUID accountId, UserRole role) {

    public AuthUser {
        role = role == null ? UserRole.MEMBER : role;
    }

    public boolean hasAnyRole(UserRole... roles) {
        return Arrays.asList(roles).contains(role);
    }

    /**
     * 게이트웨이와 같이 역할이 없거나 모르는 값이면 가장 낮은 권한인 MEMBER 로 본다.
     */
    public static UserRole parseRole(String value) {
        if (value == null || value.isBlank()) {
            return UserRole.MEMBER;
        }
        try {
            return UserRole.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return UserRole.MEMBER;
        }
    }
}
