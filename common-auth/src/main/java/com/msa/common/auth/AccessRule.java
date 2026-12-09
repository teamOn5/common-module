package com.msa.common.auth;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpMethod;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import com.msa.common.core.type.UserRole;

/**
 * yaml 의 접근 규칙 하나. 경로(와 메서드)가 맞으면 access 또는 roles 로 허용 여부를 정한다.
 */
public record AccessRule(List<PathPattern> paths, Set<String> methods, Access access, Set<UserRole> roles) {

    private static final Set<String> KNOWN_METHODS = Arrays.stream(HttpMethod.values())
            .map(HttpMethod::name)
            .collect(Collectors.toUnmodifiableSet());

    public enum Access {
        PERMIT_ALL,
        AUTHENTICATED,
        ROLES
    }

    public record Definition(List<String> paths, List<String> methods, List<String> roles, String access) {
    }

    public static AccessRule from(int index, Definition definition) {
        String name = "common.auth.access-rules[" + index + "]";
        List<String> rawPaths = clean(definition.paths());
        if (rawPaths.isEmpty()) {
            throw new IllegalStateException(name + ".paths 가 비어 있습니다");
        }
        List<PathPattern> paths = rawPaths.stream().map(path -> parsePath(name, path)).toList();

        Set<String> methods = clean(definition.methods()).stream()
                .map(method -> method.toUpperCase(Locale.ROOT))
                .peek(method -> {
                    if (!KNOWN_METHODS.contains(method)) {
                        throw new IllegalStateException(name + ".methods 에 알 수 없는 값: " + method);
                    }
                })
                .collect(Collectors.toUnmodifiableSet());

        Set<UserRole> roles = EnumSet.noneOf(UserRole.class);
        for (String role : clean(definition.roles())) {
            try {
                roles.add(UserRole.valueOf(role.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException exception) {
                throw new IllegalStateException(name + ".roles 에 알 수 없는 역할: " + role);
            }
        }

        Access access = parseAccess(name, definition.access(), roles);
        return new AccessRule(paths, methods, access, Set.copyOf(roles));
    }

    public boolean matches(String method, PathContainer path) {
        if (!methods.isEmpty() && !methods.contains(method.toUpperCase(Locale.ROOT))) {
            return false;
        }
        return paths.stream().anyMatch(pattern -> pattern.matches(path));
    }

    public boolean allows(AuthUser user) {
        return switch (access) {
            case PERMIT_ALL -> true;
            case AUTHENTICATED -> user != null;
            case ROLES -> user != null && roles.contains(user.role());
        };
    }

    @Override
    public String toString() {
        String target = access == Access.ROLES ? "roles=" + roles : "access=" + access;
        String methodText = methods.isEmpty() ? "*" : String.join(",", methods);
        return paths.stream().map(PathPattern::getPatternString).collect(Collectors.joining(","))
                + " [" + methodText + "] " + target;
    }

    private static Access parseAccess(String name, String value, Set<UserRole> roles) {
        if (value == null || value.isBlank()) {
            if (roles.isEmpty()) {
                throw new IllegalStateException(name + " 에 access 또는 roles 가 필요합니다");
            }
            return Access.ROLES;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        Access access = switch (normalized) {
            case "permit-all" -> Access.PERMIT_ALL;
            case "authenticated" -> Access.AUTHENTICATED;
            default -> throw new IllegalStateException(name + ".access 는 permit-all 또는 authenticated 입니다: " + value);
        };
        if (!roles.isEmpty()) {
            throw new IllegalStateException(name + " 에 access 와 roles 를 함께 쓸 수 없습니다");
        }
        return access;
    }

    private static PathPattern parsePath(String name, String path) {
        if (!path.startsWith("/")) {
            throw new IllegalStateException(name + ".paths 는 / 로 시작해야 합니다: " + path);
        }
        try {
            return PathPatternParser.defaultInstance.parse(path);
        } catch (RuntimeException exception) {
            throw new IllegalStateException(name + ".paths 형식이 잘못되었습니다: " + path, exception);
        }
    }

    private static List<String> clean(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .filter(value -> value != null)
                .flatMap(value -> Arrays.stream(value.split(",")))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toList();
    }
}
