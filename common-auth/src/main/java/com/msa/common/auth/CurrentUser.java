package com.msa.common.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 게이트웨이가 넣은 X-Account-Id, X-User-Role 로 {@link AuthUser} 를 만든다.
 * required 가 true 인데 계정 헤더가 없거나 UUID 가 아니면 401, false 면 null 을 넘긴다.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUser {

    boolean required() default true;
}
