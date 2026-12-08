package com.msa.common.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.msa.common.core.type.UserRole;

/**
 * 컨트롤러 메서드나 클래스에 붙여 허용할 역할을 지정한다. 메서드에 붙인 값이 우선한다.
 * 계정 헤더가 없으면 401, 역할이 맞지 않으면 403.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    UserRole[] value();
}
