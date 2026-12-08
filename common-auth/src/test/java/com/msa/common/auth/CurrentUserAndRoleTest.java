package com.msa.common.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.msa.common.core.type.UserRole;
import com.msa.common.web.exception.GlobalExceptionHandler;

class CurrentUserAndRoleTest {

    private static final String ACCOUNT = "3f9c1e2a-0000-4000-8000-000000000001";

    private MockMvc mockMvc;

    @RestController
    static class TestController {

        @GetMapping("/me")
        String me(@CurrentUser AuthUser user) {
            return user.accountId() + ":" + user.role();
        }

        @GetMapping("/optional")
        String optional(@CurrentUser(required = false) AuthUser user) {
            return user == null ? "anonymous" : user.accountId().toString();
        }

        @RequireRole({UserRole.SELLER, UserRole.MANAGER})
        @GetMapping("/seller")
        String seller() {
            return "seller";
        }
    }

    @RequireRole(UserRole.MANAGER)
    @RestController
    static class AdminController {

        @GetMapping("/admin")
        String admin() {
            return "admin";
        }

        @RequireRole(UserRole.MEMBER)
        @GetMapping("/admin/member-override")
        String override() {
            return "override";
        }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController(), new AdminController())
                .setCustomArgumentResolvers(new CurrentUserArgumentResolver())
                .addInterceptors(new RequireRoleInterceptor())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void 계정_헤더와_역할로_현재_사용자를_만든다() throws Exception {
        mockMvc.perform(get("/me").header(AuthHeaders.ACCOUNT_ID, ACCOUNT).header(AuthHeaders.USER_ROLE, "seller"))
                .andExpect(status().isOk())
                .andExpect(content().string(ACCOUNT + ":SELLER"));
        mockMvc.perform(get("/me").header(AuthHeaders.ACCOUNT_ID, ACCOUNT).header(AuthHeaders.USER_ROLE, "UNKNOWN"))
                .andExpect(content().string(ACCOUNT + ":MEMBER"));
        mockMvc.perform(get("/me").header(AuthHeaders.ACCOUNT_ID, ACCOUNT))
                .andExpect(content().string(ACCOUNT + ":MEMBER"));
    }

    @Test
    void 계정_헤더가_없거나_UUID_가_아니면_401() throws Exception {
        mockMvc.perform(get("/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("COMMON4010"));
        mockMvc.perform(get("/me").header(AuthHeaders.ACCOUNT_ID, "not-a-uuid"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void required_false_면_헤더가_없을_때_null_을_넘긴다() throws Exception {
        mockMvc.perform(get("/optional")).andExpect(content().string("anonymous"));
        mockMvc.perform(get("/optional").header(AuthHeaders.ACCOUNT_ID, ACCOUNT)).andExpect(content().string(ACCOUNT));
    }

    @Test
    void 역할이_맞지_않으면_403_헤더가_없으면_401() throws Exception {
        mockMvc.perform(get("/seller").header(AuthHeaders.ACCOUNT_ID, ACCOUNT).header(AuthHeaders.USER_ROLE, "MEMBER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("COMMON4030"));
        mockMvc.perform(get("/seller").header(AuthHeaders.ACCOUNT_ID, ACCOUNT).header(AuthHeaders.USER_ROLE, "SELLER"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/seller").header(AuthHeaders.ACCOUNT_ID, ACCOUNT).header(AuthHeaders.USER_ROLE, "MANAGER"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/seller"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 클래스에_붙인_역할을_메서드가_덮어쓴다() throws Exception {
        mockMvc.perform(get("/admin").header(AuthHeaders.ACCOUNT_ID, ACCOUNT).header(AuthHeaders.USER_ROLE, "SELLER"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin").header(AuthHeaders.ACCOUNT_ID, ACCOUNT).header(AuthHeaders.USER_ROLE, "MANAGER"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/admin/member-override").header(AuthHeaders.ACCOUNT_ID, ACCOUNT).header(AuthHeaders.USER_ROLE, "MEMBER"))
                .andExpect(status().isOk());
    }
}
