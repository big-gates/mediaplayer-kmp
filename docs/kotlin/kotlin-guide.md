# Kotlin Guide (라이브러리 작성자용)

## 가시성

| 수준 | 용도 | 예시 |
|------|------|------|
| `public` | 소비자가 직접 사용하는 API | 데이터 모델, 컨트롤러, Composable |
| `internal` | 모듈 내부 구현 상세 | 헬퍼 유틸, 캐시 홀더, 플랫폼 어댑터 |
| `private` | 클래스/파일 내부 | 구현 디테일 |

- **기본값은 `internal`**. 소비자에게 노출해야 할 것만 `public`.
- 한번 `public`으로 올리면 되돌리기 어렵다 (breaking change).

## 금지 패턴

| 패턴 | 이유 | 대안 |
|------|------|------|
| `!!` (non-null assertion) | 런타임 NPE 위험 | `?:`, `?.let`, `requireNotNull` |
| `var` in public data class | 불변성 위반 | `val` only, `copy()`로 변경 |
| `println` / `System.out` | 라이브러리는 stdout에 출력 금지 | 로깅 인터페이스 제공 또는 삭제 |
| `GlobalScope` | 코루틴 스코프 누수 | `CoroutineScope(SupervisorJob())` |
| 빈 `catch {}` | 에러 무시 | `catch (_: Throwable) { /* 의도 설명 */ }` |
| `runBlocking` | 메인 스레드 블로킹 위험 | `suspend` 함수 사용 |
| 하드코딩된 문자열 (에러 메시지 등) | 국제화/유지보수 어려움 | 상수 또는 enum 사용 |

## Data Class 규칙

```kotlin
// DO
data class Config(
    val maxSize: Long = 512L * 1024 * 1024,   // 기본값 제공
    val enabled: Boolean = true,               // val only
    val mode: Mode = Mode.Default,             // enum 기본값
)

// DON'T
data class Config(
    var maxSize: Long,                         // var 금지
    val enabled: Boolean,                      // 기본값 없음
)
```

- `val` only (절대 `var` 사용 금지)
- 모든 파라미터에 sensible default 제공
- 생성자 파라미터 순서를 바꾸지 않는다 (breaking change)
- 새 파라미터 추가 시 **끝에 추가**하고 기본값을 제공한다

## Enum vs Sealed

| 상황 | 선택 | 이유 |
|------|------|------|
| 값이 고정되고 확장 없음 | `enum class` | 간결, 직렬화 용이 |
| 향후 값 추가 예상 | `sealed interface` | enum 값 추가는 breaking |
| 각 하위타입이 다른 데이터 보유 | `sealed class` / `sealed interface` | 타입별 프로퍼티 |

```kotlin
// 고정 값 → enum
enum class CacheMode { None, Memory, Disk }

// 확장 가능 → sealed interface
sealed interface Result<out T> {
    data class Success<T>(val data: T) : Result<T>
    data class Error(val exception: Throwable) : Result<Nothing>
}
```

## 네이밍 규칙

| 대상 | 규칙 | 예시 |
|------|------|------|
| 패키지 | 소문자, 점 구분 | `com.example.library` |
| 클래스 | PascalCase 명사 | `MediaItem`, `CachePolicy` |
| 함수 | camelCase 동사 | `prepare`, `seekTo`, `setVolume` |
| 상수 | SCREAMING_SNAKE_CASE | `MAX_BUFFER_SIZE`, `DEFAULT_TIMEOUT` |
| Boolean 파라미터 | `is`/`has` 접두사 또는 형용사 | `isLive`, `enabled`, `autoPlay` |
| 팩토리 함수 | PascalCase (생성자 형태) | `HttpClient(config)` |
| 확장 함수 | 수신 타입의 관용적 네이밍 | `String.toMediaItem()` |
| 테스트 함수 | 백틱 + 설명적 이름 | `` `배터리 부족 시 프리로드 건너뜀`() `` |

## 확장 함수

- `public` 확장 함수는 API 표면을 확장하므로 신중히 추가한다.
- `internal` 유틸리티 확장은 자유롭게 사용한다.
- 기존 플랫폼 타입(String, List 등)에 대한 public 확장은 피한다 (이름 충돌 위험).

## Null 안전

```kotlin
// DO - 명시적 null 처리
fun findItem(id: String): Item? = items.firstOrNull { it.id == id }

// DO - requireNotNull로 전제 조건 명시
fun process(item: Item?) {
    val validItem = requireNotNull(item) { "Item must not be null" }
    // ...
}

// DON'T
fun process(item: Item?) {
    item!!.doSomething()  // NPE 위험
}
```

## 제네릭

- 타입 파라미터에 의미 있는 이름 사용: `T`, `R` (단순), `Key`, `Value` (명확한 역할)
- variance 명시: `out T` (생산자), `in T` (소비자)
- reified 사용 시 `inline` 함수와 함께

## Deprecation 전략

```kotlin
@Deprecated(
    message = "Use newMethod() instead",
    replaceWith = ReplaceWith("newMethod(param)"),
    level = DeprecationLevel.WARNING  // → ERROR → HIDDEN (다음 major에서)
)
fun oldMethod(param: String) { ... }
```

- WARNING: 현재 버전에서 경고
- ERROR: 다음 minor 버전에서 컴파일 에러
- HIDDEN: 다음 major 버전에서 바이너리 호환만 유지
