package com.msa.common.auth.internal;

import java.io.IOException;
import java.time.Clock;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.http.server.PathContainer;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

import com.msa.common.auth.AuthErrorResponses;
import com.msa.common.auth.AuthHeaders;
import com.msa.common.core.error.CommonErrorCode;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 요청이 게이트웨이나 서명한 서비스에서 왔는지 X-Internal-Token 으로 확인한다.
 * LOG 는 실패를 로그로만 남기고 통과시키고, ENFORCE 는 401 로 막는다.
 */
public class InternalTokenFilter extends OncePerRequestFilter implements Ordered {

    public static final int ORDER = Ordered.HIGHEST_PRECEDENCE + 20;
    private static final Logger log = LoggerFactory.getLogger(InternalTokenFilter.class);

    private final InternalToken internalToken;
    private final Mode mode;
    private final List<PathPattern> excludedPaths;
    private final Clock clock;

    public InternalTokenFilter(InternalToken internalToken, Mode mode, List<String> excludedPaths, Clock clock) {
        this.internalToken = internalToken;
        this.mode = mode;
        this.excludedPaths = excludedPaths.stream().map(PathPatternParser.defaultInstance::parse).toList();
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (mode == Mode.OFF || internalToken == null) {
            return true;
        }
        PathContainer path = PathContainer.parsePath(request.getRequestURI().substring(request.getContextPath().length()));
        return excludedPaths.stream().anyMatch(pattern -> pattern.matches(path));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        InternalToken.Result result = internalToken.verify(
                request.getHeader(AuthHeaders.INTERNAL_TOKEN),
                request.getHeader(AuthHeaders.ACCOUNT_ID),
                request.getHeader(AuthHeaders.USER_ROLE)
        );
        if (result == InternalToken.Result.VALID) {
            chain.doFilter(request, response);
            return;
        }
        if (mode == Mode.LOG) {
            log.warn("내부 토큰 검증 실패(LOG 모드라 통과): result={} {} {}", result, request.getMethod(), request.getRequestURI());
            chain.doFilter(request, response);
            return;
        }
        log.warn("내부 토큰 검증 실패로 거절: result={} {} {}", result, request.getMethod(), request.getRequestURI());
        AuthErrorResponses.write(response, CommonErrorCode.UNAUTHORIZED, clock.instant());
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    public enum Mode {
        OFF,
        LOG,
        ENFORCE
    }
}
