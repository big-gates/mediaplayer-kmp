# Testing Guide (라이브러리)

## 테스트 피라미드

```
        [ Sample App 검증 ]         ← 컴파일 + 실행 확인 (smoke test)
       [ Platform Integration ]     ← androidHostTest, androidDeviceTest, iosTest
      [   Common Unit Tests   ]     ← commonTest (주력)
```

- **commonTest** 에 가장 많은 테스트를 작성한다 (모든 플랫폼에서 실행).
- 플랫폼 통합 테스트는 플랫폼 고유 동작을 검증할 때만 사용한다.
- 샘플 앱이 컴파일되는 것 자체가 라이브러리의 smoke test 역할을 한다.

## 테스트 파일 위치

| 소스셋 | 경로 | 용도 | 실행 방법 |
|--------|------|------|-----------|
| `commonTest` | `{library}/src/commonTest/` | 플랫폼 독립 테스트 | `./gradlew :{library}:allTests` |
| `androidHostTest` | `{library}/src/androidHostTest/` | JVM 기반 Android 테스트 | `./gradlew :{library}:testDebugUnitTest` |
| `androidDeviceTest` | `{library}/src/androidDeviceTest/` | 디바이스 필요 통합 테스트 | `./gradlew :{library}:connectedDebugAndroidTest` |

## 테스트 대상

### 필수

| 대상 | 테스트 내용 |
|------|------------|
| Public API 함수 | 각 public 함수에 최소 1개 테스트 |
| 기본값 동작 | Configuration 클래스 무인자 생성 시 expected 값 |
| Data class 동작 | `copy()`, `equals()`, `hashCode()`, `toString()` |
| Enum / Sealed 값 | 모든 하위타입이 존재하는지 확인 |
| 핵심 비즈니스 로직 | 정책 판단, 조건 분기, 계산 로직 |

### 권장

| 대상 | 테스트 내용 |
|------|------------|
| 에러 핸들링 | 잘못된 입력, null, 경계 조건 |
| 플랫폼 패리티 | 동일한 시나리오가 모든 타겟에서 동일 동작 |
| 상태 전이 | 초기 상태 → 중간 상태 → 최종 상태 흐름 |
| 코루틴/Flow | `runTest` + StateFlow 값 확인 |
| 동시성 | 여러 코루틴에서 동시 호출 시 안전성 |

## Fake 패턴

소비자가 교체할 수 있는 interface에 대해 Fake를 제공한다:

```kotlin
// {library}/src/commonTest/ 내
class Fake{Name}Provider(
    private val returnValue: {Type} = {defaultValue}
) : {Name}Provider {
    var callCount = 0
        private set

    override suspend fun getValue(): {Type} {
        callCount++
        return returnValue
    }
}
```

### 사용 예시

```kotlin
@Test
fun `조건 미충족 시 동작 건너뜀`() = runTest {
    val fakeProvider = Fake{Name}Provider(returnValue = false)
    val sut = SystemUnderTest(provider = fakeProvider)

    sut.execute()

    assertEquals(0, fakeProvider.callCount)
}
```

### Fake vs Mock

| | Fake | Mock |
|---|---|---|
| 구현 | 실제 동작하는 간단한 구현 | 호출 기록만 하는 스텁 |
| 선호도 | **선호** | 필요 시에만 |
| 이유 | 테스트가 구현에 덜 결합됨 | 상호작용 검증이 필요할 때 |

## 테스트 네이밍

```kotlin
// 한국어 (프로젝트 기본)
@Test
fun `조건_미충족_시_동작_건너뜀`() { ... }

// 영어
@Test
fun `should skip action when condition is not met`() { ... }

// Given-When-Then 패턴
@Test
fun `given low battery when tick called then skip preload`() { ... }
```

## 코루틴 테스트

```kotlin
@Test
fun `suspend 함수 테스트`() = runTest {
    val controller = Controller()
    controller.prepare(testItem)

    assertEquals(State.Ready, controller.state.value)
}

@Test
fun `Flow 테스트 (Turbine)`() = runTest {
    val controller = Controller()
    controller.state.test {
        assertEquals(State.Idle, awaitItem())

        controller.start()
        assertEquals(State.Running, awaitItem())

        cancelAndIgnoreRemainingEvents()
    }
}
```

## 샘플 앱 검증

- 코드 변경 후 샘플 앱이 컴파일되는지 확인한다:
  ```bash
  ./gradlew :{sample}:assembleDebug    # Android
  ./gradlew :{sample}:linkDebugFrameworkIosSimulatorArm64  # iOS
  ```
- 샘플 앱은 별도 테스트 코드가 아닌, 라이브러리 API의 **smoke test** 역할을 한다.

## 릴리즈 전 테스트 체크리스트

1. [ ] `./gradlew :{library}:allTests` — 모든 공통 테스트 통과
2. [ ] `./gradlew :{library}:testDebugUnitTest` — Android 호스트 테스트 통과
3. [ ] `./gradlew :{sample}:assembleDebug` — 샘플 앱 Android 빌드 성공
4. [ ] 샘플 앱 실행 및 주요 기능 수동 검증
5. [ ] 새 public API에 대한 테스트 존재 확인
