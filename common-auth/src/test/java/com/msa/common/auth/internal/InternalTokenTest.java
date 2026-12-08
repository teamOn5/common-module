package com.msa.common.auth.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class InternalTokenTest {

    static final String SECRET = "test-internal-token-secret-at-least-32-bytes!";
    static final String ACCOUNT = "3f9c1e2a-0000-4000-8000-000000000001";
    static final Instant ISSUED = Instant.ofEpochSecond(1765152000L);

    private static InternalToken at(Instant now) {
        return new InternalToken(SECRET, Clock.fixed(now, ZoneOffset.UTC), Duration.ofSeconds(60));
    }

    @Test
    void 게이트웨이와_같은_형식으로_서명한다() {
        assertThat(at(ISSUED).sign(ACCOUNT, "MEMBER"))
                .isEqualTo("v1.1765152000.s2gN2EDZgu7-2WHfYZlhB0Zvm9D00ZPS8bfGNVq2vZM");
        assertThat(at(ISSUED).sign(null, null))
                .isEqualTo("v1.1765152000.RF05iWftXKLAWo86V3i-wJZkW399zIM2lz8Y2yRnuhY");
    }

    @Test
    void 서명한_값과_같은_계정_역할이면_통과한다() {
        String token = at(ISSUED).sign(ACCOUNT, "SELLER");

        assertThat(at(ISSUED.plusSeconds(60)).verify(token, ACCOUNT, "SELLER")).isEqualTo(InternalToken.Result.VALID);
        assertThat(at(ISSUED.minusSeconds(60)).verify(token, ACCOUNT, "SELLER")).isEqualTo(InternalToken.Result.VALID);
    }

    @Test
    void 계정이나_역할_헤더를_바꾸면_서명이_맞지_않는다() {
        String token = at(ISSUED).sign(ACCOUNT, "MEMBER");

        assertThat(at(ISSUED).verify(token, ACCOUNT, "MANAGER")).isEqualTo(InternalToken.Result.BAD_SIGNATURE);
        assertThat(at(ISSUED).verify(token, "other-account", "MEMBER")).isEqualTo(InternalToken.Result.BAD_SIGNATURE);
        assertThat(new InternalToken("another-secret-value-at-least-32-bytes-long", Clock.fixed(ISSUED, ZoneOffset.UTC),
                Duration.ofSeconds(60)).verify(token, ACCOUNT, "MEMBER")).isEqualTo(InternalToken.Result.BAD_SIGNATURE);
    }

    @Test
    void 발급_시각이_허용_범위를_넘으면_만료다() {
        String token = at(ISSUED).sign(ACCOUNT, "MEMBER");

        assertThat(at(ISSUED.plusSeconds(61)).verify(token, ACCOUNT, "MEMBER")).isEqualTo(InternalToken.Result.EXPIRED);
        assertThat(at(ISSUED.minusSeconds(61)).verify(token, ACCOUNT, "MEMBER")).isEqualTo(InternalToken.Result.EXPIRED);
    }

    @Test
    void 형식이_틀리거나_없으면_거른다() {
        InternalToken token = at(ISSUED);

        assertThat(token.verify(null, ACCOUNT, "MEMBER")).isEqualTo(InternalToken.Result.MISSING);
        assertThat(token.verify(" ", ACCOUNT, "MEMBER")).isEqualTo(InternalToken.Result.MISSING);
        assertThat(token.verify("v2.1765152000.abc", ACCOUNT, "MEMBER")).isEqualTo(InternalToken.Result.MALFORMED);
        assertThat(token.verify("v1.not-a-number.abc", ACCOUNT, "MEMBER")).isEqualTo(InternalToken.Result.MALFORMED);
        assertThat(token.verify("v1.1765152000", ACCOUNT, "MEMBER")).isEqualTo(InternalToken.Result.MALFORMED);
        assertThat(token.verify("v1.1765152000.", ACCOUNT, "MEMBER")).isEqualTo(InternalToken.Result.MALFORMED);
    }

    @Test
    void 비밀_키가_32바이트보다_짧으면_만들_수_없다() {
        assertThatThrownBy(() -> new InternalToken("short", Clock.systemUTC(), Duration.ofSeconds(60)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
