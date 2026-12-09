package com.msa.common.auth;

import java.io.IOException;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.RequestPath;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import com.msa.common.auth.internal.InternalTokenFilter;
import com.msa.common.core.error.CommonErrorCode;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 게이트웨이 헤더로 {@link AuthContextHolder} 를 채우고, yaml 접근 규칙 중 처음 맞는 규칙으로 401 / 403 을 판단한다.
 * 맞는 규칙이 없는 경로는 통과시킨다.
 */
public class AccessRuleFilter extends OncePerRequestFilter implements Ordered {

    public static final int ORDER = InternalTokenFilter.ORDER + 10;
    private static final Logger log = LoggerFactory.getLogger(AccessRuleFilter.class);

    private final List<AccessRule> rules;
    private final List<PathPattern> excludedPaths;
    private final Clock clock;

    public AccessRuleFilter(List<AccessRule> rules, List<String> excludedPaths, Clock clock) {
        this.rules = List.copyOf(rules);
        this.excludedPaths = excludedPaths.stream().map(PathPatternParser.defaultInstance::parse).toList();
        this.clock = clock;
    }

    public List<AccessRule> rules() {
        return rules;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        AuthUser user = CurrentUserArgumentResolver.resolve(
                request.getHeader(AuthHeaders.ACCOUNT_ID),
                request.getHeader(AuthHeaders.USER_ROLE)
        ).orElse(null);
        AuthUser previous = AuthContextHolder.current().orElse(null);
        AuthContextHolder.set(user);
        try {
            Optional<CommonErrorCode> denied = check(request, user);
            if (denied.isPresent()) {
                log.debug("접근 규칙으로 거절: {} {} {}", denied.get().code(), request.getMethod(), request.getRequestURI());
                AuthErrorResponses.write(response, denied.get(), clock.instant());
                return;
            }
            chain.doFilter(request, response);
        } finally {
            AuthContextHolder.set(previous);
        }
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    private Optional<CommonErrorCode> check(HttpServletRequest request, AuthUser user) {
        if (rules.isEmpty() || HttpMethod.OPTIONS.matches(request.getMethod())) {
            return Optional.empty();
        }
        PathContainer path = RequestPath.parse(request.getRequestURI(), request.getContextPath()).pathWithinApplication();
        if (excludedPaths.stream().anyMatch(pattern -> pattern.matches(path))) {
            return Optional.empty();
        }
        for (AccessRule rule : rules) {
            if (!rule.matches(request.getMethod(), path)) {
                continue;
            }
            if (rule.allows(user)) {
                return Optional.empty();
            }
            return Optional.of(user == null ? CommonErrorCode.UNAUTHORIZED : CommonErrorCode.FORBIDDEN);
        }
        return Optional.empty();
    }
}
