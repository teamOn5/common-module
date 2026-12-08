package com.msa.common.auth.internal;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * 게이트웨이와 같은 형식의 X-Internal-Token 을 만들고 검증한다.
 *
 * <pre>
 * v1.{issuedAt}.{base64url(무패딩) HMAC-SHA256(secret, "v1\n" + issuedAt + "\n" + accountId + "\n" + role)}
 * </pre>
 * accountId, role 은 같은 요청의 X-Account-Id, X-User-Role 값이고 없으면 빈 문자열이다.
 */
public final class InternalToken {

    public static final int MIN_SECRET_BYTES = 32;
    static final String VERSION = "v1";
    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;
    private final Clock clock;
    private final Duration maxSkew;

    public InternalToken(String secret, Clock clock, Duration maxSkew) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException("internal token secret must be at least 32 bytes");
        }
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
        this.clock = clock;
        this.maxSkew = maxSkew;
    }

    public String sign(String accountId, String role) {
        long issuedAt = clock.instant().getEpochSecond();
        return VERSION + "." + issuedAt + "." + signature(issuedAt, accountId, role);
    }

    public Result verify(String token, String accountId, String role) {
        if (token == null || token.isBlank()) {
            return Result.MISSING;
        }
        String[] parts = token.trim().split("\\.", -1);
        if (parts.length != 3 || !VERSION.equals(parts[0]) || parts[2].isEmpty()) {
            return Result.MALFORMED;
        }
        long issuedAt;
        try {
            issuedAt = Long.parseLong(parts[1]);
        } catch (NumberFormatException exception) {
            return Result.MALFORMED;
        }
        long now = clock.instant().getEpochSecond();
        if (Math.abs(now - issuedAt) > maxSkew.toSeconds()) {
            return Result.EXPIRED;
        }
        byte[] expected = signature(issuedAt, accountId, role).getBytes(StandardCharsets.US_ASCII);
        byte[] actual = parts[2].getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, actual) ? Result.VALID : Result.BAD_SIGNATURE;
    }

    String signature(long issuedAt, String accountId, String role) {
        String payload = VERSION + "\n" + issuedAt + "\n" + nullToEmpty(accountId) + "\n" + nullToEmpty(role);
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("internal token signing failed", exception);
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public enum Result {
        VALID,
        MISSING,
        MALFORMED,
        EXPIRED,
        BAD_SIGNATURE
    }
}
