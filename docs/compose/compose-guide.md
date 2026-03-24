# Compose Guide (라이브러리 Composable)

> 이 가이드는 라이브러리가 **노출하는** Composable에 적용된다.
> 앱의 화면/네비게이션 Composable과는 다른 관심사를 다룬다.

## Composable 시그니처 패턴

```kotlin
@Composable
expect fun {Name}(
    modifier: Modifier = Modifier,     // 항상 포함
    controller: {Name}Controller,      // 외부에서 주입
    data: {DataType},                  // 필수 데이터
    enabled: Boolean = true,           // Boolean은 sensible default
    onEvent: ((Event) -> Unit)? = null, // 콜백은 nullable + default null
)
```

### 규칙

| 규칙 | 설명 |
|------|------|
| `modifier: Modifier = Modifier` | 항상 포함. 소비자가 크기/레이아웃 제어 가능 |
| Controller/State는 파라미터로 받음 | Composable 내부에서 생성하지 않음 |
| Boolean 기본값 | 안전하고 일반적인 쪽으로 |
| 콜백 파라미터 | nullable + default null로 선택적 |
| 최소 파라미터 | 구현 상세를 노출하지 않음 |

## Effect 패턴

### LaunchedEffect — 비동기 오케스트레이션

```kotlin
LaunchedEffect(key) {
    controller.prepare(data)
    if (autoPlay) controller.play()
}
```

- **key**: 데이터 변경 시에만 재실행되도록 식별자를 key로 사용
- 부수효과가 있는 로직(prepare, play, network call)은 LaunchedEffect 안에서만

### DisposableEffect — 리소스 등록/해제

```kotlin
DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
        when (event) {
            Lifecycle.Event.ON_START -> controller.resume()
            Lifecycle.Event.ON_STOP -> controller.pause()
            else -> Unit
        }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
    }
}
```

- `onDispose`에서 **반드시** 정리
- 네이티브 리소스, 리스너, 옵저버 등에 사용

### remember — 내부 상태

```kotlin
// DO - 라이브러리 내부에서만 필요한 파생 상태
val derivedValue = remember(key) { computeExpensiveValue(key) }

// DON'T - 소비자가 관리해야 할 상태를 내부에서 생성
val controller = remember { Controller() }  // 외부에서 주입받아야 함
```

## 플랫폼별 구현 패턴

### Android — AndroidView

```kotlin
@Composable
actual fun {Name}(modifier: Modifier, controller: Controller, /* ... */) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            NativeView(context).also { controller.attachTo(it) }
        },
        update = { view ->
            controller.attachTo(view)
        },
        onRelease = {
            controller.release()
        }
    )
    // 공통 오케스트레이션 호출
    OrchestrateEffect(controller, /* ... */)
}
```

### iOS — UIKitView

```kotlin
@Composable
actual fun {Name}(modifier: Modifier, controller: Controller, /* ... */) {
    UIKitView(
        modifier = modifier,
        factory = {
            UIView().also { controller.attachTo(it) }
        },
        update = { view ->
            controller.attachTo(view)
            controller.onLayoutChanged()
        },
        onRelease = {
            controller.release()
        }
    )
    OrchestrateEffect(controller, /* ... */)
}
```

### 공통 오케스트레이션

```kotlin
// commonMain — internal
@Composable
internal fun OrchestrateEffect(controller: Controller, /* ... */) {
    LaunchedEffect(/* keys */) { /* 공통 로직 */ }
}
```

- 양쪽 플랫폼 actual에서 호출하여 로직 중복을 제거한다.

## 금지사항

| 금지 | 이유 |
|------|------|
| Material 테마/컴포넌트 강제 사용 | 소비자의 테마를 침범하지 않음 |
| `remember { ViewModel() }` | 라이브러리는 앱이 아님 |
| Composable 내부에서 Controller 생성 | 소비자가 lifecycle 관리해야 함 |
| `LocalContext.current` 외부 노출 | 플랫폼 컨텍스트를 소비자에게 요구하지 않음 |
| `mutableStateOf` 남발 | 상태는 Controller의 StateFlow로 관리 |
| 하드코딩 크기/색상 | Modifier와 테마에 위임 |
| `@Preview` 의존 코드 | 라이브러리 런타임에 영향 없어야 함 |

## Compose 리소스

- **라이브러리 모듈에 리소스를 포함하지 않는다** (이미지, 문자열, 파일 등).
- 리소스가 필요한 경우 소비자가 제공하도록 파라미터로 받는다.
- 샘플 앱(`{sample}/`)에서만 `composeResources`를 사용한다.
