package com.msa.common.web.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.msa.common.core.error.CommonErrorCode;
import com.msa.common.core.error.ServerErrorEvent;
import com.msa.common.core.error.ServerErrorNotifier;

class GlobalExceptionHandlerAlertTest {

    private static MockMvc mockMvcWith(ServerErrorNotifier notifier) {
        return MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler(notifier))
                .build();
    }

    @Test
    void 응답이_5xx_면_알림을_보낸다() throws Exception {
        List<ServerErrorEvent> events = new ArrayList<>();
        MockMvc mockMvc = mockMvcWith(events::add);

        mockMvc.perform(get("/test/business-5xx"))
                .andExpect(status().is(CommonErrorCode.EXTERNAL_SERVICE_ERROR.status().value()));

        assertThat(events).hasSize(1);
        assertThat(events.get(0).code()).isEqualTo(CommonErrorCode.EXTERNAL_SERVICE_ERROR.code());
        assertThat(events.get(0).method()).isEqualTo("GET");
        assertThat(events.get(0).path()).isEqualTo("/test/business-5xx");
    }

    @Test
    void 응답이_4xx_면_알림을_보내지_않는다() throws Exception {
        List<ServerErrorEvent> events = new ArrayList<>();
        MockMvc mockMvc = mockMvcWith(events::add);

        mockMvc.perform(get("/test/business"))
                .andExpect(status().is(CommonErrorCode.ALREADY_DELETED.status().value()));

        assertThat(events).isEmpty();
    }

    @Test
    void 알림_전송이_실패해도_응답은_원래_상태코드로_나간다() throws Exception {
        ServerErrorNotifier failing = event -> {
            throw new IllegalStateException("webhook down");
        };
        MockMvc mockMvc = mockMvcWith(failing);

        mockMvc.perform(get("/test/business-5xx"))
                .andExpect(status().is(CommonErrorCode.EXTERNAL_SERVICE_ERROR.status().value()));
    }
}
