# Coroutine Guide (라이브러리)

## 라이브러리의 코루틴 계약

라이브러리가 소비자에게 제공하는 코루틴 인터페이스의 규칙:

### suspend 함수

```kotlin
// DO - 호출자의 디스패처에서 시작, 내부에서 필요 시 전환
suspend fun prepare(item: Item) {
    // 메인에서 시작해도 안전
    withContext(Dispatchers.IO) {
        // I/O 작업
    }
    // 메인으로 복귀
}

// DON'T - 소비자에게 특정 디스패처 요구
/** Must be called on Dispatchers.IO */  // ← 이렇게 하지 않는다
suspend fun prepare(item: Item) { ... }
```

- 호출자의 디스패처에서 시작한다.
- I/O나 CPU 집약적 작업은 내부에서 `withContext`로 전환한다.
- **소비자에게 특정 디스패처에서 호출할 것을 요구하지 않는다.**

### StateFlow 노출

```kotlin
// DO - 소비자가 자신의 스코프에서 collect
abstract val events: StateFlow<Event>

// DON'T - 콜백 기반 API
fun setOnEventListener(listener: (Event) -> Unit)
```

- 상태는 `StateFlow`로 노출한다.
- 소비자가 자신의 scope에서 `collect`한다.
- `SharedFlow`는 이벤트 스트림(일회성 알림)에 사용한다.

### 내부 스코프

```kotlin
class Controller {
    // 라이브러리가 관리하는 내부 스코프
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun doSomethingAsync() {
        scope.launch { /* 비동기 작업 */ }
    }

    fun release() {
        scope.cancel()  // 스코프 정리
    }
}
```

- `CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)` 패턴 사용
- `SupervisorJob`: 자식 코루틴 실패가 다른 자식에 전파되지 않음
- `Dispatchers.Main.immediate`: UI 스레드에서 즉시 실행 (불필요한 디스패치 방지)
- **소비자에게 스코프를 노출하지 않는다**
- `release()` / `stop(release = true)` 등으로 정리 수단을 제공한다

## 소비자에게 요구하지 않는 것

| 요구하지 않는 것 | 이유 |
|----------------|------|
| 특정 디스패처에서 호출 | 라이브러리가 내부에서 적절히 전환 |
| 스코프 전달/주입 | 라이브러리가 자체 스코프 관리 |
| 스코프 취소 책임 | `release()` 메서드로 정리 |
| `runBlocking` 사용 | 메인 스레드 블로킹 위험 |

## Flow 패턴

### StateFlow — 지속적 상태

```kotlin
private val _state = MutableStateFlow(InitialState)
val state: StateFlow<State> = _state.asStateFlow()

// 업데이트
_state.update { it.copy(position = newPosition) }
```

- 항상 최신 값을 가진다
- `asStateFlow()`로 읽기 전용 노출
- `update {}`로 thread-safe 업데이트

### Channel — 일회성 이벤트 (내부 사용)

```kotlin
// 내부에서만 사용, 외부에는 노출하지 않음
private val _errors = Channel<Throwable>(Channel.BUFFERED)
internal val errors: Flow<Throwable> = _errors.receiveAsFlow()
```

### Flow 변환

```kotlin
// 소비자에게 유용한 파생 상태 제공 가능
val isPlaying: StateFlow<Boolean> = state
    .map { it.playbackState == PlaybackState.Playing }
    .stateIn(scope, SharingStarted.Eagerly, false)
```

## 취소 처리

```kotlin
suspend fun download(item: Item) {
    try {
        // 긴 작업
        withContext(Dispatchers.IO) { /* ... */ }
    } catch (e: CancellationException) {
        // 취소는 정상 흐름 — 다시 throw해야 함
        cleanup()
        throw e
    } catch (e: Exception) {
        // 실제 에러 처리
        _state.update { it.copy(error = e) }
    }
}
```

- `CancellationException`은 **절대 삼키지 않는다** (re-throw).
- `finally` 블록에서 리소스 정리.
- `NonCancellable` 컨텍스트는 정리 작업에서만 사용.

## 테스트

```kotlin
@Test
fun `상태 변경 테스트`() = runTest {
    val controller = TestController()
    controller.doAction()

    // StateFlow 값 확인
    assertEquals(ExpectedState, controller.state.value)
}
```

- `runTest`로 코루틴 테스트 환경 구성
- `Turbine` 라이브러리로 Flow 테스트 가능
- `TestDispatcher` 사용 시 `advanceTimeBy()`, `advanceUntilIdle()` 활용
