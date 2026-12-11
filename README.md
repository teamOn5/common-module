# common-module

MSA 서비스들이 공통으로 사용하는 모듈 모음입니다.
각 모듈은 독립된 라이브러리로 GitHub Packages 에 배포됩니다.

- Spring Boot 4.1.2 (BOM 으로 의존성 버전 관리)
- Java 17
- Gradle (Groovy DSL), group `com.teamon5`, 패키지 루트 `com.msa.common`

## 모듈 구성

| 모듈 | 설명 |
|---|---|
| `common-core` | 에러 코드, 공통 예외, 공통 enum, 페이지 결과 |
| `common-web` | 공통 응답 객체, 전역 예외 처리 |
| `common-monitoring` | Actuator, Micrometer, Prometheus 기본 설정 |
| `common-event` | Kafka 이벤트 Envelope, JSON 직렬화 |
| `common-auth` | 게이트웨이 헤더로 현재 사용자 · 역할 검사 (어노테이션 · yaml 경로 규칙), `X-Internal-Token` 검증 · 서명 |

> 모든 하위 모듈은 `java-library` 로 빌드되며 Spring Boot 플러그인을 적용하지 않습니다 (bootJar 생성 X).

---

## 서비스에서 사용하기

### 1. GitHub Packages 저장소 추가

GitHub Packages 는 **읽을 때도 인증이 필요**합니다.

인증 정보는 환경변수 또는 `~/.gradle/gradle.properties` 중 하나로 지정합니다 (환경변수가 우선).

환경변수 (CI 등)

```bash
GITHUB_USERNAME=본인-github-id
GITHUB_TOKEN=ghp_xxx   # read:packages 권한 토큰
```

또는 `~/.gradle/gradle.properties` (커밋하지 말 것)

```properties
githubUsername=본인-github-id
githubToken=ghp_xxx   # read:packages 권한 토큰
```

서비스 `build.gradle`

```groovy
repositories {
    mavenCentral()
    maven {
        name = "GithubPackages"
        url = uri("https://maven.pkg.github.com/teamon5/common-module")
        credentials {
            username = System.getenv("GITHUB_USERNAME") ?: findProperty("githubUsername")
            password = System.getenv("GITHUB_TOKEN") ?: findProperty("githubToken")
        }
    }
}
```

### 2. 필요한 모듈 의존성 추가

```groovy
dependencies {
    implementation 'com.teamon5:common-monitoring:<버전>'
}
```

버전은 저장소의 Releases 또는 태그(`common-monitoring-v*`)에서 확인합니다.

---

## common-core

모든 계층(domain, application, adapter)과 모든 서비스가 사용하는 최하위 모듈입니다.
외부 의존성은 `spring-web` (`HttpStatus`) 하나만 사용합니다 (`api` 로 전이).

| 패키지 | 내용 |
|---|---|
| `com.msa.common.core.error` | `ErrorCode`, `CommonErrorCode`, `BusinessException`, `ErrorCodeValidator` |
| `com.msa.common.core.type` | `UserRole`, `ShopRole`, `MediaType` |
| `com.msa.common.core.page` | `PageConstants`, `PageResult`, `CursorResult` |

### 에러 코드 규칙

| 구분 | 예시 | 용도 |
|---|---|---|
| enum 상수명 | `COUPON_NOT_FOUND` | 코드에서 참조하는 이름 |
| `code()` | `"COUPON4040"` | 응답 JSON 의 `code` 필드 |
| `status()` | `HttpStatus.NOT_FOUND` | HTTP 상태 코드, 응답 JSON 의 `status` 필드 (`value()` 로 404) |

- code 형식: `{도메인 접두사}{HTTP 상태 3자리}{순번 0~2자리}`, 전부 대문자 (`^[A-Z]+(\d{3})\d{0,2}$`)
  - 예: `COUPON404`, `COUPON4040`, `COUPON40401`
- code 안의 상태 3자리는 `status().value()` 와 같아야 합니다
- `HttpStatus` 는 Spring 의 `org.springframework.http.HttpStatus` 입니다

각 서비스는 자기 에러 코드 enum 을 만들고, 테스트에서 규칙을 검증합니다.

```java
public enum CouponErrorCode implements ErrorCode {
    COUPON_NOT_FOUND(HttpStatus.NOT_FOUND, "COUPON4040", "쿠폰을 찾을 수 없습니다."),
    COUPON_EXPIRED(HttpStatus.BAD_REQUEST, "COUPON4000", "만료된 쿠폰입니다.");
    // 생성자, status(), code(), message()
}

@Test
void 에러_코드_규칙을_지킨다() {
    ErrorCodeValidator.validate(CouponErrorCode.values());
}
```

### 예외

예외는 `BusinessException` 하나로 통일합니다. detail 은 **로그용**이고, 사용자 응답에는 `errorCode.message()` 를 씁니다.

```java
throw new BusinessException(CouponErrorCode.COUPON_NOT_FOUND, "couponId=" + couponId);
```

---

## common-web

웹 어댑터(Controller)에서 사용하는 공통 응답 객체와 전역 예외 처리입니다.
의존성만 추가하면 `GlobalExceptionHandler` 가 자동 등록됩니다 (서블릿 웹 애플리케이션).

```groovy
dependencies {
    implementation 'com.teamon5:common-web:<버전>'
}
```

Spring Web, Validation 은 `compileOnly` 라서 서비스에 `spring-boot-starter-webmvc`(또는 `-web`), `spring-boot-starter-validation` 이 있어야 합니다.

### 응답 형식

```json
{
  "status": 400,
  "code": "COMMON4000",
  "message": "입력값이 올바르지 않습니다.",
  "data": null,
  "errors": [
    { "field": "discountRate", "value": 150, "reason": "할인율은 100 이하여야 합니다." }
  ],
  "timestamp": "2026-11-24T10:00:00.000Z"
}
```

- 필드 순서는 고정이고, null 필드도 포함됩니다.
- `errors` 는 필드 에러가 없으면 `null` 입니다.
- `password`, `token`, `secret` 이 들어간 필드의 `value` 는 `null` 로 마스킹됩니다.

### Controller 에서 사용

HTTP 상태 코드와 body 의 `status` 가 항상 같도록 `ApiResponses` 로 응답합니다.

```java
@GetMapping("/coupons/{id}")
public ResponseEntity<ApiResponse<CouponResponse>> get(@PathVariable Long id) {
    return ApiResponses.ok(couponService.get(id));
}

@PostMapping("/coupons")
public ResponseEntity<ApiResponse<CouponResponse>> create(@Valid @RequestBody CouponRequest request) {
    return ApiResponses.created(couponService.create(request));
}
```

### 예외 처리

| 예외 | 에러 코드 |
|---|---|
| `BusinessException` | 예외의 errorCode |
| `MethodArgumentNotValidException`, `BindException`, `HandlerMethodValidationException`, `ConstraintViolationException` | `INVALID_INPUT` (필드별 errors) |
| `MethodArgumentTypeMismatchException` | `INVALID_TYPE_VALUE` |
| `MissingServletRequestParameterException` | `MISSING_PARAMETER` |
| `HttpMessageNotReadableException` | `INVALID_JSON` |
| `HttpRequestMethodNotSupportedException` | `METHOD_NOT_ALLOWED` |
| `NoResourceFoundException`, `NoHandlerFoundException` | `NOT_FOUND` |
| 그 외 `Exception` | `INTERNAL_SERVER_ERROR` (내부 메시지 노출 안 함) |

직접 처리하고 싶으면 `GlobalExceptionHandler` 를 상속한 빈을 등록하면 기본 핸들러는 등록되지 않습니다.

---

## common-monitoring

의존성만 추가하면 별도 코드나 설정 없이 아래 기본값이 적용됩니다.

| 설정 | 기본값 | 설명 |
|---|---|---|
| `management.endpoints.web.exposure.include` | `health,info,prometheus` | Actuator 엔드포인트 노출 |
| `management.metrics.tags.application` | `${spring.application.name:unknown}` | 모든 메트릭에 서비스 이름 태그 부여 |
| `management.metrics.distribution.percentiles-histogram.http.server.requests` | `true` | p95/p99 레이턴시 집계용 히스토그램 |
| `eureka.instance.metadata-map[prometheus.scrape]` | `true` | Prometheus `eureka_sd_configs` 수집 대상 표시 |
| `eureka.instance.metadata-map[prometheus.path]` | `/actuator/prometheus` | Prometheus 수집 경로 |
| `eureka.instance.prefer-ip-address` | `true` | 컨테이너 환경에서 IP 로 등록 |

포함된 의존성 (`api` 로 전이): `spring-boot-starter-actuator`, `micrometer-registry-prometheus`

### 사용 방법

```yaml
# application.yml
spring:
  application:
    name: order-service
```

서비스 실행 후 `http://localhost:8080/actuator/prometheus` 에서 메트릭에
`application="order-service"` 태그가 붙어 있으면 정상입니다.

### 기본값 변경

기본값은 **가장 낮은 우선순위**로 등록되므로 서비스 설정에 같은 키를 쓰면 그 값이 적용됩니다.

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,prometheus   # info 제외
  metrics:
    tags:
      application: custom-name
```

### 동작 원리

`MonitoringEnvironmentPostProcessor` 가 `META-INF/spring.factories` 로 등록되어,
애플리케이션 시작 시 `commonMonitoringDefaults` 라는 property source 를 맨 뒤(최저 우선순위)에 추가합니다.

Spring Boot 3 서비스에서도 동작합니다. Boot 3 는 `org.springframework.boot.env.EnvironmentPostProcessor` 키로
등록된 `LegacyMonitoringEnvironmentPostProcessor` 를, Boot 4 는 `MonitoringEnvironmentPostProcessor` 를 사용하며,
두 키가 모두 읽혀도 기본값은 한 번만 등록됩니다.

---

## common-event

Kafka 로 주고받는 이벤트의 공통 구조(Envelope)와 String(JSON) 직렬화를 제공합니다.
Spring, spring-kafka 에 의존하지 않으며 Kafka 연동은 각 서비스 어댑터에서 `StringSerializer` / `StringDeserializer` 로 처리합니다.

```groovy
implementation 'com.teamon5:common-event:<버전>'
```

이벤트 추가 방법, 발행·수신 예시는 [common-event/README.md](common-event/README.md) 를 참고합니다.

---

## common-auth

게이트웨이가 넣은 헤더로 현재 사용자와 역할을 다루고, 요청이 게이트웨이(또는 서명한 서비스)를 거쳤는지 `X-Internal-Token` 으로 확인합니다.
Spring MVC(Servlet) 서비스에서 자동 설정됩니다.

```groovy
implementation 'com.teamon5:common-auth:<버전>'
```

### 전체 흐름

```mermaid
sequenceDiagram
    participant C as 클라이언트
    participant G as gateway-server
    participant A as 서비스 A (common-auth)
    participant B as 서비스 B (common-auth)
    C->>G: Authorization: Bearer {JWT}
    G->>G: JWT 검증, 클라이언트가 보낸 인증 헤더 제거
    G->>A: X-Account-Id, X-User-Role, X-Internal-Token(서명)
    A->>A: InternalTokenFilter 서명 검증
    A->>A: AccessRuleFilter 경로 규칙, AuthContextHolder 채움
    A->>A: 컨트롤러 @CurrentUser, @RequireRole
    A->>B: Feign / RestClient + 서명 인터셉터
    B->>B: 같은 필터로 검증
```

1. **게이트웨이**: JWT 를 검증하고, 클라이언트가 보낸 `X-Account-Id` · `X-User-Role` · `X-Internal-Token` 을 지운 뒤 토큰의 계정 · 역할로 다시 넣고 서명합니다.
   하위 호환으로 `X-User-Id`, `X-User-UUID` 에도 같은 계정 ID 를 넣습니다.
2. **`InternalTokenFilter`** (가장 먼저 실행): `X-Internal-Token` 이 `X-Account-Id` · `X-User-Role` 과 맞게 서명됐는지 봅니다. 실패하면 `mode` 에 따라 경고만 남기거나(`LOG`) 401 로 막습니다(`ENFORCE`).
3. **`AccessRuleFilter`**: yaml `access-rules` 로 401 · 403 을 처리하고, 요청 동안 `AuthContextHolder` 에 현재 사용자를 담습니다.
4. **컨트롤러**: `@CurrentUser` 로 사용자를 받고 `@RequireRole` 로 역할을 확인합니다.
5. **서비스 간 호출**: 서명 인터셉터가 현재 사용자를 `X-Account-Id` · `X-User-Role` 로 채우고 다시 서명합니다. 받는 서비스는 2~4 를 똑같이 거칩니다.

게이트웨이와 모든 서비스는 같은 비밀 키(조직 시크릿 `INTERNAL_TOKEN_SECRET`)를 씁니다. 값이 다르면 서명 검증이 실패합니다.

`ENFORCE` 일 때 요청별 결과 (dev 에서 확인한 동작)

| 요청 | 결과 |
|---|---|
| 게이트웨이 경유, 로그인 사용자 | 통과 |
| 게이트웨이 경유, 클라이언트가 `X-Account-Id` · `X-User-Role` 을 위조 | 게이트웨이가 토큰의 계정 · 역할로 덮어써 통과 (본인으로 처리) |
| 서비스 포트로 직접 호출 (서명 없음) | 401 `COMMON4010` |
| 직접 호출 + 헤더 위조 또는 가짜 `X-Internal-Token` | 401 `COMMON4010` |
| 서명 인터셉터를 붙인 서비스 간 호출 | 통과 |
| 인터셉터 없는 서비스 간 호출 | 401 `COMMON4010` |

### 서비스 적용 순서

1. 의존성 추가: `implementation 'com.teamon5:common-auth:<버전>'`
2. 배포 설정에 비밀 키 연결 (워크플로 env → compose environment)

   ```yaml
   # .github/workflows/deploy-*.yml
   env:
     INTERNAL_TOKEN_SECRET: ${{ secrets.INTERNAL_TOKEN_SECRET }}

   # docker-compose.*.yml
   environment:
     INTERNAL_TOKEN_SECRET: ${INTERNAL_TOKEN_SECRET:-}
     COMMON_AUTH_INTERNAL_TOKEN_MODE: ${COMMON_AUTH_INTERNAL_TOKEN_MODE:-LOG}
   ```
3. `application.yml` 에 모드와 접근 규칙 작성 ([yaml 경로 규칙](#yaml-경로-규칙으로-역할-검사))

   ```yaml
   common:
     auth:
       internal-token:
         mode: ${COMMON_AUTH_INTERNAL_TOKEN_MODE:LOG}
       access-rules:
         - paths: /internal/**, /api/v1/internal/**
           access: permit-all
         - paths: /api/v1/**
           access: authenticated
   ```
4. 컨트롤러의 `@RequestHeader("X-Account-Id")` 를 `@CurrentUser` 로 바꾼다 (선택, 응답이 401 `COMMON4010` 으로 통일됨)
5. 다른 서비스를 호출하는 클라이언트에 서명 인터셉터 등록 ([서비스 간 호출에 서명](#서비스-간-호출에-서명)). Feign 은 자동으로 붙으므로 RestClient 만 등록합니다
6. `LOG` 로 배포 → 로그에 `내부 토큰 검증 실패` 경고가 없는지 확인 → `ENFORCE` 로 전환
   - 받는 서비스는 자기를 호출하는 서비스가 모두 서명을 붙인 뒤에 `ENFORCE` 로 바꿉니다.
   - `ENFORCE` 에서는 서비스 포트로 직접 여는 Swagger 호출도 401 이 됩니다. dev 는 `LOG` 로 두고 필요할 때만 `ENFORCE` 로 확인하는 것을 권장합니다
     (예: user-service `deploy-dev.yml` 수동 실행 입력 `internal_token_mode`).

### 게이트웨이가 넣는 헤더

| 헤더 | 값 |
|---|---|
| `X-Account-Id` | JWT sub (accountUuid). `X-User-Id`, `X-User-UUID` 도 같은 값이지만 이 모듈은 `X-Account-Id` 만 읽는다 |
| `X-User-Role` | `MEMBER` / `SELLER` / `MANAGER`. 없거나 모르는 값은 `MEMBER` 로 본다 |
| `X-Internal-Token` | `v1.{발급 epoch 초}.{base64url(무패딩) HMAC-SHA256(secret, "v1\n{발급시각}\n{accountId}\n{role}")}` |

### 현재 사용자 · 역할 검사

```java
@GetMapping("/api/v1/orders")
public ResponseEntity<ApiResponse<List<OrderResponse>>> orders(@CurrentUser AuthUser user) {
    UUID accountId = user.accountId();
    ...
}

@GetMapping("/api/v1/lives")
public ... lives(@CurrentUser(required = false) AuthUser user) { ... }   // 비로그인이면 null

@RequireRole({UserRole.SELLER, UserRole.MANAGER})   // 메서드나 클래스, 메서드가 우선
@PostMapping("/api/v1/seller/shops/{shopId}/lives")
public ... create(@CurrentUser AuthUser user, ...) { ... }
```

| 상황 | 응답 |
|---|---|
| `@CurrentUser` 인데 `X-Account-Id` 가 없거나 UUID 가 아님 | 401 `COMMON4010` |
| `@RequireRole` 역할이 맞지 않음 | 403 `COMMON4030` |

401·403 JSON 은 common-web 의 `GlobalExceptionHandler` 가 만듭니다. 상점 관리자 여부 같은 자원 단위 권한은 각 서비스가 확인합니다.

### 서비스 · AOP 에서 현재 사용자 조회

```java
AuthUser user = AuthContextHolder.require();                    // 없으면 401 COMMON4010
Optional<AuthUser> maybe = AuthContextHolder.current();
Optional<UUID> accountId = AuthContextHolder.currentAccountId();
```

- `AccessRuleFilter` 가 요청마다 헤더로 채우고 요청이 끝나면 비웁니다. 값은 `@CurrentUser` 와 같습니다.
- `@Async`, Kafka 컨슈머, 스케줄러(Outbox 등) 스레드에서는 비어 있습니다. 필요한 값은 메서드 인자나 이벤트에 담아 넘깁니다.

### yaml 경로 규칙으로 역할 검사

```yaml
common:
  auth:
    access-rules:
      - paths: /internal/**, /api/v1/internal/**
        access: permit-all            # 서비스 간 호출 (계정 헤더 없음)
      - paths: /api/v1/seller/**
        roles: SELLER, MANAGER
      - paths: /api/v1/products/**
        methods: GET
        access: permit-all
      - paths: /api/v1/**
        access: authenticated         # 로그인만 필요 (역할 무관)
```

| 항목 | 설명 |
|---|---|
| `paths` | Spring `PathPattern` (`/**`, `/{id}`), 쉼표로 여러 개 |
| `methods` | 생략하면 모든 메서드 |
| `roles` | `MEMBER` / `SELLER` / `MANAGER` 중 하나라도 맞으면 허용 |
| `access` | `permit-all` (누구나) 또는 `authenticated` (로그인만). `roles` 와 함께 쓸 수 없음 |

| 상황 | 응답 |
|---|---|
| 규칙이 로그인을 요구하는데 `X-Account-Id` 가 없거나 UUID 가 아님 | 401 `COMMON4010` |
| 로그인은 했지만 역할이 맞지 않음 | 403 `COMMON4030` |

- **위에서부터 처음 맞는 규칙 하나만** 적용합니다. 구체적인 경로를 위에, 넓은 경로를 아래에 둡니다. 기동 시 규칙 목록을 INFO 로그로 출력합니다.
- 맞는 규칙이 없는 경로는 통과합니다. 규칙을 적지 않으면 동작이 바뀌지 않습니다.
- 역할 · 메서드 · `access` 오타나 `/` 로 시작하지 않는 경로는 기동에 실패합니다.
- `OPTIONS` 와 `access-rules-excluded-paths` (기본 `/actuator/**,/v3/api-docs/**,/swagger-ui/**,/swagger-ui.html,/error`) 는 검사하지 않습니다.
- 경로는 Spring MVC 와 같은 방식으로 해석합니다 (컨텍스트 경로 제외, 퍼센트 인코딩 해제, `;` 파라미터 무시).
- `@RequireRole` 과 함께 쓰면 둘 다 통과해야 합니다.
- 401·403 JSON 은 필터가 `ApiResponse` 형식으로 직접 씁니다.

적용 체크리스트

1. **`/internal/**` 같은 서비스 간 호출 경로를 `permit-all` 로 맨 위에 둔다.** 내부 호출에는 계정 헤더가 없어 넓은 규칙에 걸리면 401 이 됩니다.
2. **기존 컨트롤러 테스트에 헤더를 넣거나 테스트에서 규칙을 끈다** (`common.auth.access-rules-enabled: false`).
3. **헤더 위조를 막는 것은 `internal-token.mode: ENFORCE` 부터다.** `LOG` · `OFF` 에서는 서비스 포트로 직접 `X-User-Role: MANAGER` 를 보내면 규칙을 통과하므로 기동 시 WARN 로그를 남깁니다.

### X-Internal-Token 검증

```yaml
common:
  auth:
    internal-token:
      secret: ${INTERNAL_TOKEN_SECRET:}   # 생략하면 환경변수 INTERNAL_TOKEN_SECRET, 게이트웨이와 같은 값 (32바이트 이상)
      mode: LOG                           # OFF | LOG | ENFORCE
      max-skew: 60s
      excluded-paths: /actuator/**,/v3/api-docs/**,/swagger-ui/**,/swagger-ui.html,/error
```

| mode | 검증 실패 시 |
|---|---|
| `OFF` | 검사하지 않음 |
| `LOG` (기본) | WARN 로그만 남기고 통과 |
| `ENFORCE` | 401 `COMMON4010` 으로 막음 |

- 서명에 계정·역할이 들어가므로 토큰을 그대로 둔 채 `X-Account-Id`, `X-User-Role` 을 바꾸면 실패합니다.
- 비밀 키가 없으면 `LOG` 는 검사하지 않고 기동하며, `ENFORCE` 는 기동에 실패합니다. 32바이트보다 짧은 키도 기동에 실패합니다.
- 먼저 `LOG` 로 배포해 실패 로그가 없는지 본 뒤 `ENFORCE` 로 바꿉니다.

### 서비스 간 호출에 서명

게이트웨이를 거치지 않는 호출(`/internal/**` 등)은 호출하는 쪽이 서명해야 받는 쪽 `ENFORCE` 를 통과합니다.
외부 API(결제 등) 호출에는 붙이지 않도록, 서비스 간 호출 클라이언트에만 등록합니다.

RestClient

```java
RestClient shopClient = RestClient.builder()
        .baseUrl("http://shop-service")
        .requestInterceptor(new InternalTokenClientInterceptor(signer))   // signer: InternalTokenSigner 빈
        .build();
```

OpenFeign (설정 없음)

Feign 이 있는 서비스는 common-auth 가 서명 인터셉터를 전역으로 등록하므로 따로 설정할 것이 없습니다.
외부 API 로 토큰이 새지 않도록, `url` 없이 서비스 이름으로 호출하는 클라이언트에만 서명합니다.

```java
@FeignClient(name = "shop-service")                                   // 서명함 (http://shop-service)
public interface ShopFeignClient { ... }

@FeignClient(name = "toss", url = "https://api.tosspayments.com")     // 서명하지 않음 (외부 API)
public interface TossClient { ... }
```

`url` 을 지정한 내부 호출 클라이언트는 `InternalFeignConfig` 를 지정합니다. 지정한 클라이언트에만 적용됩니다.

```java
@FeignClient(name = "shop-service", url = "${shop.url}", configuration = InternalFeignConfig.class)
public interface ShopFeignClient { ... }
```

| 설정 | 기본값 | 설명 |
|---|---|---|
| `common.auth.internal-token.feign.enabled` | `true` | `false` 면 전역 인터셉터를 등록하지 않음 (`InternalFeignConfig` 는 그대로 동작) |

- 서비스 이름 판단: 클라이언트 `url` 의 호스트가 `name` 과 같으면(대소문자 무시) 서비스 간 호출로 봅니다. `http://shop-service/api`, `http://shop-service:8080` 도 포함됩니다.
- common-auth 는 Feign 을 `compileOnly` 로만 쓰므로, Feign 을 쓰는 서비스에 이미 있는 `spring-cloud-starter-openfeign` 으로 동작합니다. Feign 이 없는 서비스에는 등록되지 않습니다.

#### 사용자 헤더는 `X-Account-Id` / `X-User-Role` 로 통일

- 서명은 나가는 요청의 `X-Account-Id`, `X-User-Role` 값으로 만듭니다. 다른 이름의 헤더(`X-User-Id`, `X-User-UUID` 등)는 서명 대상이 아니라 위조를 막지 못하므로 쓰지 않습니다.
- 나가는 요청에 `X-Account-Id` 가 없으면 현재 요청 사용자(`AuthContextHolder`)의 계정 · 역할을 자동으로 채웁니다. 호출 코드에서 헤더를 넣을 필요가 없습니다.
- 직접 넣은 `X-Account-Id` 가 있으면 그 값을 그대로 쓰고 그 값으로 서명합니다.
- 현재 사용자가 없으면(익명 요청, `@Async` · Kafka 컨슈머 · 스케줄러) 빈 계정으로 서명합니다. 비동기 스레드에서 사용자를 넘겨야 하면 `X-Account-Id` 를 직접 넣습니다.
- 비밀 키가 없으면 토큰은 붙이지 않고 계정 헤더만 채웁니다.

### 문제 해결

| 증상 | 원인 · 조치 |
|---|---|
| 기동 실패 `common.auth.internal-token.mode=ENFORCE 인데 비밀 키가 없습니다` | `INTERNAL_TOKEN_SECRET` 이 컨테이너까지 전달되지 않음. 워크플로 env 와 compose environment 를 확인 |
| 기동 실패 `internal token secret must be at least 32 bytes` | 비밀 키가 32바이트 미만 |
| 기동 시 `내부 토큰 비밀 키가 없어 X-Internal-Token 검증을 하지 않습니다` | `LOG` 인데 키가 없음. 검증이 꺼진 상태 |
| 경고 `result=MISSING` | 호출한 쪽이 서명하지 않음. 게이트웨이 배포에 키가 없거나, RestClient 에 인터셉터가 없거나, `url` 을 지정한 Feign 클라이언트에 `InternalFeignConfig` 가 없음 |
| 경고 `result=BAD_SIGNATURE` | 호출한 쪽과 키 값이 다르거나, 서명한 뒤 `X-Account-Id` · `X-User-Role` 이 바뀜 |
| 경고 `result=EXPIRED` | 발급 시각이 `max-skew`(기본 60초)를 넘음. 서버 시계 차이 확인 |
| 경고 `result=MALFORMED` | `X-Internal-Token` 형식이 `v1.{초}.{서명}` 이 아님 |
| `/internal/**` 호출이 401 | 접근 규칙에서 `permit-all` 이 넓은 규칙보다 아래에 있음, 또는 `ENFORCE` 인데 호출한 쪽이 서명하지 않음 |
| `ENFORCE` 후 Swagger 직접 호출이 401 | 정상 동작. 게이트웨이를 거치거나 dev 를 `LOG` 로 둔다 |
| `@Async` · Kafka 컨슈머에서 `AuthContextHolder` 가 비어 있음 | 요청 스레드에서만 채워짐. 필요한 값을 인자나 이벤트로 넘긴다 |

---

## 배포 (CI/CD)

`main` 에 push 되면 **모듈별로 변경사항을 감지해 바뀐 모듈만** 배포합니다.
워크플로: `.github/workflows/publish.yml`, 배포 계획 계산: `.github/scripts/release-plan.sh`

### 태그 규칙

태그 형식은 `<모듈명>-v<버전>` 입니다 (예: `common-monitoring-v0.1.0`).
루트 프로젝트(`common-module`)는 배포하지 않습니다.

### 현재 버전

**마지막 태그와 GitHub Packages 에 배포된 최신 버전 중 큰 값**을 현재 버전으로 봅니다.
태그가 빠져 있어도 이미 배포된 버전을 다시 올리지 않습니다 (스크립트가 경고를 출력합니다).

### 변경 감지 기준

모듈별 마지막 태그 이후의 커밋 중, **해당 모듈 디렉토리**(`common-xxx/`)를 건드린 커밋만 봅니다.

공통 빌드 파일(`build.gradle`, `settings.gradle`, `gradle.properties`, `gradle/`) 변경으로는 배포되지 않습니다.
Spring Boot 버전 업처럼 모든 모듈을 다시 배포해야 하면 [수동 배포](#수동-배포)로 대상 모듈을 지정합니다.

모듈 목록은 `settings.gradle` 의 `include` 에서 자동으로 읽으므로, 모듈을 추가해도 CI 를 수정할 필요가 없습니다.

### 버전 결정 (Conventional Commits)

| 커밋 메시지 | 버전 |
|---|---|
| `feat!:`, `fix!:` 등 또는 본문에 `BREAKING CHANGE:` | major |
| `feat:` | minor |
| `fix:`, `perf:` | patch |
| `docs:`, `chore:`, `refactor:`, `test:`, `ci:` 등 | 배포 안 함 |

콜론 앞 공백도 허용합니다 (`feat : 공통 예외 및 에러코드 추가` 도 minor).

배포 대상은 커밋 메시지의 scope 가 아니라 **변경된 파일 경로**로 결정됩니다.
scope 는 이력을 읽기 쉽게 하는 용도로 쓰면 됩니다.

```
feat(monitoring): 공통 태그에 env 추가          → common-monitoring 만 minor
fix(core): ErrorCode 메시지 오타 수정            → common-core 만 patch
feat: common-web 모듈 추가 (settings.gradle 수정)  → common-web 만 minor
fix: Spring Boot 업그레이드 (build.gradle 만 수정)  → 배포 안 함 (필요하면 수동 배포)
```

### 배포 흐름

1. 모듈별 배포 계획 계산 (새 버전, 태그)
2. `./gradlew build` 로 전체 빌드와 테스트
3. 바뀐 모듈을 **하나씩** `publish` 하고, 성공한 모듈은 바로 태그와 GitHub Release 생성 (노트에는 해당 모듈 경로의 커밋만 포함)
4. 한 모듈이 실패해도 나머지 모듈은 계속 배포하고, 마지막에 실패한 모듈을 표시하며 워크플로를 실패 처리

배포하지 않는 모듈도 현재 버전을 Gradle 에 전달하므로, 모듈 간 의존(`api project(':common-core')`)이
POM 에 올바른 버전으로 기록됩니다.

### 수동 배포

GitHub → Actions → **Publish packages to GitHub Packages** → Run workflow

| 입력 | 설명 |
|---|---|
| `bump` | `auto` (커밋 메시지로 결정) / `patch` / `minor` / `major` (강제) |
| `modules` | 대상 모듈. 쉼표 구분, 비우면 전체 (예: `common-monitoring,common-core`) |

예: `bump=patch`, `modules=common-monitoring` → 변경이 없어도 `common-monitoring` 만 patch 배포

### 로컬에서 배포 계획 미리 보기

Git Bash 에서:

```bash
bash .github/scripts/release-plan.sh auto
cat release-plan.txt version-args.txt
rm release-plan.txt version-args.txt
```

로컬 Maven 저장소에 배포해서 서비스에서 테스트하려면:

```bash
./gradlew :common-monitoring:publishToMavenLocal
```

서비스 `repositories` 에 `mavenLocal()` 을 추가하고 `0.0.1-SNAPSHOT` 으로 받으면 됩니다.

### 주의

- GitHub Packages 는 **같은 버전을 다시 올릴 수 없습니다**. 태그는 지우지 않습니다.
- 아직 한 번도 배포되지 않은 모듈에 다른 모듈이 의존하면 POM 이 `0.0.0` 을 가리킬 수 있습니다
  (스크립트가 경고를 출력합니다). 처음에는 관련 모듈을 함께 배포하세요.

---

## 로컬 빌드

```bash
./gradlew build
```

모듈별 버전을 지정해서 빌드하려면:

```bash
./gradlew build -Pversion.common-monitoring=1.0.0
```

## 새 모듈 추가하기

1. `settings.gradle` 에 `include 'common-xxx'` 추가
2. `common-xxx/build.gradle` 생성 (Java toolchain, Lombok, 테스트 의존성, 배포 설정은 루트 `subprojects` 블록에서 자동 적용)
3. 의존성 버전은 명시하지 않음 (Spring Boot BOM 사용)
4. `feat(xxx): ...` 커밋으로 push 하면 `common-xxx-v0.1.0` 으로 첫 배포

## 디스코드 웹훅 에러 알림

5xx 응답이 나갈 때 `common-web` 이 디스코드 웹훅으로 알림을 보냅니다. 웹훅 URL 을 설정한 서비스에서만 동작합니다.

```yaml
common:
  monitoring:
    discord:
      webhook-url: ${DISCORD_WEBHOOK_URL:}
```

- 알림 대상: `GlobalExceptionHandler` 가 처리하는 5xx 응답 (4xx 는 보내지 않음)
- 메시지 항목: 서비스 이름, 환경(활성 프로필), 에러 코드, API 경로, 예외 클래스, 예외 메시지
- 전송은 비동기로 하며, 전송이 실패해도 원래 응답에는 영향을 주지 않습니다.
- 웹훅 URL 은 코드에 넣지 말고 환경변수나 외부 설정으로만 주입합니다.
- 직접 알림 로직을 쓰려면 `ServerErrorNotifier` 빈을 등록하면 Discord 구현 대신 사용됩니다.
