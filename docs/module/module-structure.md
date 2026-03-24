# Module Structure

## 모듈 개요

```
{project-root}/
├── {library}/       # 배포 대상 라이브러리
├── {sample}/        # 샘플 공유 모듈 (Compose Multiplatform UI, 사용 예시)
├── androidApp/      # Android 앱 진입점 (AGP 9.0.0+ 필수 분리)
├── iosApp/          # iOS Xcode 프로젝트 래퍼
├── gradle/          # 버전 카탈로그, 래퍼
└── build.gradle.kts # 루트 빌드 설정
```

> `{library}`, `{sample}`은 프로젝트별 모듈명으로 교체한다.

---

## {library}/ — 라이브러리 모듈

Maven 좌표: `{groupId}:{artifactId}`

### 빌드 설정 (AGP 9.0.0+)

AGP 9.0.0부터 `com.android.library` 플러그인을 KMP 모듈에 별도로 적용하지 않는다.
KMP 플러그인의 `androidLibrary()` 타겟을 사용한다.

```kotlin
// {library}/build.gradle.kts
plugins {
    kotlin("multiplatform")
    // com.android.library 플러그인을 직접 적용하지 않는다
}

kotlin {
    // AGP 9.0.0+: androidLibrary() 타겟 사용
    androidLibrary {
        namespace = "{package}"
        compileSdk = 35
        minSdk = 24
    }

    iosArm64()
    iosSimulatorArm64()
    // 필요 시 추가 타겟
}
```

> **마이그레이션 참고**: 기존 `id("com.android.library")` + `android { }` 블록을 `androidLibrary { }` 타겟으로 전환한다.

### 소스셋 구조

| 소스셋 | 경로 | 용도 |
|--------|------|------|
| `commonMain` | `{library}/src/commonMain/kotlin/{package}/` | 공통 API 선언 (expect, abstract, data class, enum, interface) |
| `androidMain` | `{library}/src/androidMain/kotlin/{package}/` | Android 구현 |
| `iosMain` | `{library}/src/iosMain/kotlin/{package}/` | iOS 구현 |
| `jvmMain` | `{library}/src/jvmMain/kotlin/{package}/` | JVM Desktop 구현 (해당 시) |
| `jsMain` | `{library}/src/jsMain/kotlin/{package}/` | JS/Wasm 구현 (해당 시) |
| `commonTest` | `{library}/src/commonTest/` | 플랫폼 독립 테스트 (주력) |
| `androidUnitTest` | `{library}/src/androidUnitTest/` | JVM 기반 Android 단위 테스트 |
| `androidInstrumentedTest` | `{library}/src/androidInstrumentedTest/` | 디바이스/에뮬레이터 테스트 |

> **AGP 9.0.0+ 테스트 소스셋 변경**: `androidHostTest` → `androidUnitTest`, `androidDeviceTest` → `androidInstrumentedTest`로 변경되었다.

### 중간 소스셋 (필요 시)

멀티 타겟 라이브러리에서 공통 코드를 공유할 때 사용한다:

```
commonMain
├── nativeMain          # iOS + macOS + Linux 등 네이티브 공통
│   ├── appleMain       # iOS + macOS 공통
│   │   ├── iosMain
│   │   └── macosMain
│   └── linuxMain
├── jvmMain
└── jsMain
```

### 의존성 원칙

| 종류 | 규칙 |
|------|------|
| commonMain 의존성 | KMP 호환 라이브러리만 (kotlinx-coroutines, kotlinx-serialization 등) |
| 플랫폼 의존성 | 해당 플랫폼 소스셋에서만 선언 |
| 의존성 전이 | `api()` vs `implementation()` 신중히 선택. 소비자에게 노출할 것만 `api()` |

```kotlin
// build.gradle.kts 예시
sourceSets {
    commonMain.dependencies {
        implementation(libs.kotlinx.coroutines.core)  // 내부 사용
        api(libs.kotlinx.serialization.core)          // 소비자에게도 필요
    }
    androidMain.dependencies {
        implementation(libs.some.android.library)     // 플랫폼 전용
    }
}
```

---

## {sample}/ — 샘플 공유 모듈

- 라이브러리 사용법을 보여주는 **living documentation**
- Compose Multiplatform UI와 공통 샘플 로직을 포함하는 **KMP 공유 모듈**
- **절대 배포하지 않는다**
- `implementation(projects.{library})`로 라이브러리를 소비자 입장에서 사용한다

```kotlin
// {sample}/build.gradle.kts
plugins {
    kotlin("multiplatform")
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    // 샘플 공유 모듈은 Android 타겟으로 androidLibrary()를 사용한다
    androidLibrary {
        namespace = "{package}.sample"
        compileSdk = 35
        minSdk = 24
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(projects.{library})
            implementation(compose.runtime)
            implementation(compose.material3)
        }
    }
}
```

### 샘플 앱 규칙

- 리소스(이미지, 파일, 문자열)는 샘플 모듈에만 배치한다. 라이브러리에는 리소스를 포함하지 않는다.
- 샘플 모듈에서 사용하는 코드가 라이브러리에 추가되어서는 안 된다.
- 새로운 라이브러리 기능 추가 시, 샘플에 사용 예시를 함께 추가하는 것을 권장한다.
- 샘플은 라이브러리의 **모든 주요 기능**을 시연해야 한다.

---

## androidApp/ — Android 앱 모듈 (AGP 9.0.0+ 필수)

AGP 9.0.0부터 `com.android.application` 플러그인은 반드시 **독립된 모듈**에서 적용해야 한다.
KMP 모듈(`{sample}`)에 `com.android.application`을 함께 적용할 수 없다.

```kotlin
// androidApp/build.gradle.kts
plugins {
    id("com.android.application")
    kotlin("android")
}

android {
    namespace = "{package}.sample.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "{package}.sample"
        minSdk = 24
        targetSdk = 35
    }
}

dependencies {
    implementation(projects.{sample})
}
```

### androidApp 모듈 규칙

- Android 앱 진입점(`Activity`, `Application` 클래스)만 포함한다.
- UI 로직은 `{sample}/` 공유 모듈에 Compose Multiplatform으로 작성한다.
- `androidApp/`은 가능한 한 얇게(thin) 유지한다. `{sample}` 모듈을 호출하는 껍데기 역할만 수행한다.
- Android 전용 설정(퍼미션, 매니페스트 설정 등)만 이 모듈에 배치한다.

```kotlin
// androidApp/src/main/kotlin/.../MainActivity.kt
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SampleApp()  // {sample} 모듈의 Composable 호출
        }
    }
}
```

### 모듈 의존 방향

```
androidApp  ──depends──▶  {sample}  ──depends──▶  {library}
iosApp      ──depends──▶  {sample}  ──depends──▶  {library}
```

| from | to | 허용? |
|------|----|-------|
| `androidApp` | `{sample}` | O (Android 진입점) |
| `androidApp` | `{library}` | O (직접 사용도 가능하나, `{sample}` 경유 권장) |
| `iosApp` | `{sample}` | O (iOS 진입점) |
| `{sample}` | `{library}` | O (소비자 관계) |
| `{library}` | `{sample}` | **X** (라이브러리는 샘플에 의존 금지) |
| `{library}` | `androidApp` | **X** |

---

## 파일 추가 가이드

| 추가할 것 | 위치 |
|----------|------|
| 새 public API (data class, enum, interface) | `{library}/src/commonMain/.../` |
| 새 expect/actual 쌍 | commonMain + 각 플랫폼 Main |
| 플랫폼 내부 헬퍼 (`internal`) | `{library}/src/{platform}Main/.../` |
| 데모/예시 UI (Compose Multiplatform) | `{sample}/src/commonMain/` |
| 테스트 미디어/리소스 파일 | `{sample}/src/commonMain/composeResources/` |
| Android Activity / Application | `androidApp/src/main/` |
| Android 매니페스트 / 퍼미션 | `androidApp/src/main/AndroidManifest.xml` |
| Fake 테스트 구현체 | `{library}/src/commonTest/` |
