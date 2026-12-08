package com.msa.common.auth;

import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class RequireRoleInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        RequireRole rule = AnnotatedElementUtils.findMergedAnnotation(method.getMethod(), RequireRole.class);
        if (rule == null) {
            rule = AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), RequireRole.class);
        }
        if (rule == null) {
            return true;
        }
        AuthUser user = CurrentUserArgumentResolver.resolve(
                request.getHeader(AuthHeaders.ACCOUNT_ID),
                request.getHeader(AuthHeaders.USER_ROLE)
        ).orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED, "account header missing or invalid"));
        if (!user.hasAnyRole(rule.value())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN, "role " + user.role() + " not allowed");
        }
        return true;
    }
}
