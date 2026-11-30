package com.msa.common.event;

import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;

import com.msa.common.core.error.ErrorCodeValidator;

class EventErrorCodeTest {

    @Test
    void 에러_코드_규칙을_지킨다() {
        assertThatCode(() -> ErrorCodeValidator.validate(EventErrorCode.values())).doesNotThrowAnyException();
    }
}
