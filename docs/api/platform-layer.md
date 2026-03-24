# Platform Layer Guide

## expect/actual 전략

KMP 라이브러리에서 플랫폼 추상화를 위한 세 가지 패턴:

### 패턴 1: 추상 기반 클래스 + expect class

전체 API 시그니처가 많을 때 사용한다.

```kotlin
// commonMain
abstract class Base{Name}() {
    abstract val events: StateFlow<{Name}Event>
    abstract suspend fun action(param: Param)
    // ... 모든 API 정의
}

expect class {Name}Controller() : Base{Name} {
    override val events: StateFlow<{Name}Event>
    override suspend fun action(param: Param)
}

// androidMain
actual class {Name}Controller actual constructor() : Base{Name}() {
    actual override val events: StateFlow<{Name}Event> = ...
    actual override suspend fun action(param: Param) { /* Android 구현 */ }
}

// iosMain
actual class {Name}Controller actual constructor() : Base{Name}() {
    actual override val events: StateFlow<{Name}Event> = ...
    actual override suspend fun action(param: Param) { /* iOS 구현 */ }
}
```

**장점**: 계약을 한 곳(abstract class)에서 관리. 새 API 추가 시 컴파일러가 누락을 잡아줌.
**단점**: expect class의 override 선언이 반복적.

### 패턴 2: expect fun

Composable 함수나 단순 팩토리에 사용한다.

```kotlin
// commonMain
@Composable
expect fun Platform{Name}(
    modifier: Modifier = Modifier,
    controller: {Name}Controller,
    // ...
)

// androidMain
@Composable
actual fun Platform{Name}(modifier: Modifier, controller: {Name}Controller) {
    AndroidView(factory = { /* Android 네이티브 뷰 */ })
}

// iosMain
@Composable
actual fun Platform{Name}(modifier: Modifier, controller: {Name}Controller) {
    UIKitView(factory = { /* iOS 네이티브 뷰 */ })
}
```

### 패턴 3: expect class + typealias

플랫폼 타입을 직접 매핑할 때 사용한다.

```kotlin
// commonMain
expect class PlatformContext

// androidMain
actual typealias PlatformContext = Application

// iosMain
actual typealias PlatformContext = Unit  // iOS는 별도 컨텍스트 불필요 시
```

## 패턴 선택 기준

| 상황 | 선택 | 이유 |
|------|------|------|
| 다수의 메서드를 가진 컨트롤러/매니저 | 패턴 1 (abstract + expect class) | 계약 관리 용이 |
| Composable UI 컴포넌트 | 패턴 2 (expect fun) | 클래스가 아닌 함수 |
| 단순 팩토리 / 유틸 함수 | 패턴 2 (expect fun) | 간결 |
| 플랫폼 타입 직접 노출 | 패턴 3 (typealias) | 래핑 오버헤드 없음 |
| 소비자가 교체 가능해야 함 | interface (expect/actual 아님) | 테스트 시 Fake 주입 |

## expect/actual vs interface

| | expect/actual | interface |
|---|---|---|
| 용도 | 플랫폼별 **구현 제공** | 소비자가 **교체 가능** |
| 생성 | `expect class Foo()` — 직접 생성 | `interface Foo` — 구현체 주입 |
| 테스트 | 플랫폼별 테스트 필요 | Fake로 대체 가능 |
| 예시 | `PlatformContext`, `PlatformFileManager` | `Logger`, `NetworkInfoProvider` |

**권장**: 소비자가 커스터마이징할 수 있어야 하는 것은 interface로, 플랫폼 구현이 고정인 것은 expect/actual로 구현한다.

## Android 구현 가이드

- 초기화가 필요한 경우 `Application.onCreate()`에서 수행한다.
  ```kotlin
  // object에 Application 컨텍스트 보관
  object {Library}Platform {
      lateinit var context: PlatformContext
      fun init(context: PlatformContext) { this.context = context }
  }
  ```
- Android 전용 API(actual에만 존재하는 메서드)는 최소화한다.
- `@UnstableApi` 등 플랫폼 opt-in 어노테이션은 actual 구현 내에서만 처리한다.
- `internal` 헬퍼/유틸은 플랫폼 모듈 내에 자유롭게 생성한다.

## iOS 구현 가이드

- `PlatformContext = Unit` 패턴으로 초기화 불필요하게 만들 수 있다.
- `kotlinx.cinterop`의 `@ExperimentalForeignApi` 사용 시 actual 내부에만 적용한다.
- iOS 전용 API는 최소화한다.
- UIKit 뷰 관련 작업은 메인 스레드에서 수행한다 (`dispatch_async(dispatch_get_main_queue())`).

## 새 expect/actual 추가 체크리스트

1. [ ] `commonMain`에 expect 선언 (abstract class/fun/class)
2. [ ] `androidMain`에 actual 구현
3. [ ] `iosMain`에 actual 구현
4. [ ] 다른 타겟이 있으면 해당 타겟에도 actual 구현 (jvmMain, jsMain 등)
5. [ ] 플랫폼 전용 API(actual에만 존재)는 최소화 — 가능하면 common으로 추상화
6. [ ] KDoc 작성
7. [ ] 테스트 작성 (commonTest에서 API 계약 테스트)
8. [ ] `docs/api/platform-layer.md` 갱신
