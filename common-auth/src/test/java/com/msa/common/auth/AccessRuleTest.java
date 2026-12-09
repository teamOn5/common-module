package com.msa.common.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.msa.common.core.type.UserRole;

class AccessRuleTest {

    private static AccessRule.Definition definition(List<String> paths, List<String> methods, List<String> roles, String access) {
        return new AccessRule.Definition(paths, methods, roles, access);
    }

    @Test
    void 쉼표로_적은_경로와_역할을_나눈다() {
        AccessRule rule = AccessRule.from(0, definition(List.of("/a/**, /b/**"), List.of("get, post"), List.of("seller, MANAGER"), null));

        assertThat(rule.paths()).hasSize(2);
        assertThat(rule.methods()).containsExactlyInAnyOrder("GET", "POST");
        assertThat(rule.access()).isEqualTo(AccessRule.Access.ROLES);
        assertThat(rule.roles()).containsExactlyInAnyOrder(UserRole.SELLER, UserRole.MANAGER);
    }

    @Test
    void access_값을_읽는다() {
        assertThat(AccessRule.from(0, definition(List.of("/a"), null, null, "Permit-All")).access())
                .isEqualTo(AccessRule.Access.PERMIT_ALL);
        assertThat(AccessRule.from(0, definition(List.of("/a"), null, null, "authenticated")).access())
                .isEqualTo(AccessRule.Access.AUTHENTICATED);
    }

    @Test
    void 허용_여부를_판단한다() {
        AuthUser member = new AuthUser(UUID.randomUUID(), UserRole.MEMBER);
        AuthUser seller = new AuthUser(UUID.randomUUID(), UserRole.SELLER);
        AccessRule roles = AccessRule.from(0, definition(List.of("/a"), null, List.of("SELLER"), null));
        AccessRule authenticated = AccessRule.from(0, definition(List.of("/a"), null, null, "authenticated"));

        assertThat(roles.allows(seller)).isTrue();
        assertThat(roles.allows(member)).isFalse();
        assertThat(roles.allows(null)).isFalse();
        assertThat(authenticated.allows(member)).isTrue();
        assertThat(authenticated.allows(null)).isFalse();
    }

    @Test
    void 잘못된_규칙은_예외() {
        assertThatThrownBy(() -> AccessRule.from(1, definition(List.of(), null, List.of("SELLER"), null)))
                .hasMessageContaining("access-rules[1].paths");
        assertThatThrownBy(() -> AccessRule.from(0, definition(List.of("api/**"), null, List.of("SELLER"), null)))
                .hasMessageContaining("/ 로 시작");
        assertThatThrownBy(() -> AccessRule.from(0, definition(List.of("/a"), null, List.of("SELER"), null)))
                .hasMessageContaining("SELER");
        assertThatThrownBy(() -> AccessRule.from(0, definition(List.of("/a"), List.of("GETT"), List.of("SELLER"), null)))
                .hasMessageContaining("GETT");
        assertThatThrownBy(() -> AccessRule.from(0, definition(List.of("/a"), null, null, null)))
                .hasMessageContaining("access 또는 roles");
        assertThatThrownBy(() -> AccessRule.from(0, definition(List.of("/a"), null, null, "deny")))
                .hasMessageContaining("deny");
        assertThatThrownBy(() -> AccessRule.from(0, definition(List.of("/a"), null, List.of("SELLER"), "permit-all")))
                .hasMessageContaining("함께");
    }
}
