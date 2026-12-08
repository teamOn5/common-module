package com.msa.common.auth;

import java.util.Optional;
import java.util.UUID;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import com.msa.common.core.error.BusinessException;
import com.msa.common.core.error.CommonErrorCode;

public class CurrentUserArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUser.class)
                && AuthUser.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory
    ) {
        Optional<AuthUser> user = resolve(
                webRequest.getHeader(AuthHeaders.ACCOUNT_ID),
                webRequest.getHeader(AuthHeaders.USER_ROLE)
        );
        CurrentUser annotation = parameter.getParameterAnnotation(CurrentUser.class);
        if (user.isEmpty() && annotation != null && annotation.required()) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED, "account header missing or invalid");
        }
        return user.orElse(null);
    }

    static Optional<AuthUser> resolve(String accountId, String role) {
        if (accountId == null || accountId.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new AuthUser(UUID.fromString(accountId.trim()), AuthUser.parseRole(role)));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
