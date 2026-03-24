# AGENTS.md

## 목적
- 이 파일은 KMP 오픈소스 **라이브러리** 프로젝트의 전반 지침을 관리한다.
- 이 프로젝트는 어플리케이션이 아니다. Feature 모듈, ViewModel, Navigation, DI 구성은 존재하지 않는다.
- 모듈/기능별 세부 지침은 `docs/` 하위 문서에서 관리한다.
- 모듈 경로에 `AGENTS.md`를 분산 생성하지 않는다.

---

## 에이전트 문서 라우팅

> 작업 대상 파일 경로를 보고, 아래 테이블에서 **반드시 읽어야 할 문서**를 먼저 참조한다.

| 작업 대상 경로 패턴 | 읽어야 할 문서 |
|-------------------|--------------|
| `{library}/src/commonMain/**` | [api-design.md](docs/api/api-design.md), [platform-layer.md](docs/api/platform-layer.md) |
| `{library}/src/androidMain/**` | [platform-layer.md](docs/api/platform-layer.md) (Android 섹션) |
| `{library}/src/iosMain/**` | [platform-layer.md](docs/api/platform-layer.md) (iOS 섹션) |
| `{library}/build.gradle.kts`, `gradle/**` | [publishing-guide.md](docs/publishing/publishing-guide.md) |
| `{sample}/**` | [module-structure.md](docs/module/module-structure.md) (Sample App 섹션) |
| `**/*Test.kt`, `**/*Test*.kt` | [testing-guide.md](docs/convention/testing-guide.md) |
| `**/*Composable*.kt`, `**/ui/**` | [compose-guide.md](docs/compose/compose-guide.md) |
| `**/*Flow*.kt`, `**/*State*.kt` | [coroutine-guide.md](docs/coroutine/coroutine-guide.md) |
| `**/*.kt` (기타) | [kotlin-guide.md](docs/kotlin/kotlin-guide.md) |

> **플레이스홀더**: `{library}`는 라이브러리 모듈명, `{sample}`은 샘플 앱 모듈명으로 교체한다.

---

## 프로젝트 전반 원칙

### 모듈 역할

| 모듈 | 역할 | 배포 |
|------|------|------|
| `{library}/` | 오픈소스 라이브러리. Maven Central 배포 대상 | `{groupId}:{artifactId}` |
| `{sample}/` | 샘플 공유 모듈. Compose Multiplatform UI와 사용 예시를 포함하는 KMP 모듈 | 배포하지 않음 |
| `androidApp/` | Android 앱 진입점. AGP 9.0.0+에서 필수 분리 모듈 | 배포하지 않음 |

### API 설계
- 기본 가시성은 `internal`. 소비자가 필요한 것만 `public`으로 노출한다.
- 모든 공통 API는 `commonMain`에 선언한다. 플랫폼별 구현은 expect/actual로 분리한다.
- 소비자 친화적 기본값을 제공한다 (data class의 파라미터에 sensible defaults).
- 모든 public 클래스/함수에 KDoc을 작성한다.

### 의존 방향

| from | to | 허용? |
|------|----|-------|
| `{sample}` | `{library}` | O (소비자 관계) |
| `{library}` | `{sample}` | **X** (라이브러리는 샘플에 의존 금지) |
| `{library}/commonMain` | 플랫폼 API 직접 호출 | **X** (expect/actual 사용) |
| `{library}/androidMain` | Android 프레임워크/라이브러리 | O (플랫폼 구현 상세) |
| `{library}/iosMain` | iOS 프레임워크 | O (플랫폼 구현 상세) |

### 하위 호환성
- 선택적 파라미터(with default) 추가 = non-breaking
- 파라미터 제거 = breaking
- enum 값 추가 = breaking (`when` 완전 매칭 깨짐)
- SemVer: pre-1.0은 minor bump에 breaking 허용, post-1.0은 major bump 필요

### TDD
- 새 기능/버그 수정 시 테스트를 먼저 작성한다 (Red → Green → Refactor).
- Fake 기반 테스트를 선호한다. 인터페이스 분리가 Fake 교체를 가능하게 한다.
- 테스트 작성 규칙은 [testing-guide.md](docs/convention/testing-guide.md)를 참조한다.

---

## 에이전트 판단 규칙

### 새 파일/클래스를 어디에 만들어야 하는가?

| 만들려는 것 | 위치 | 근거 |
|-----------|------|------|
| 새 public data class / enum / interface | `{library}/src/commonMain/.../` | 모든 public API는 common에 |
| 새 expect/actual 쌍 | `commonMain` + `androidMain` + `iosMain` | 플랫폼 추상화 |
| 플랫폼 전용 헬퍼 (`internal`) | `{library}/src/{platform}Main/.../` | 플랫폼 구현 상세 |
| 사용 예시 / 데모 UI | `{sample}/src/commonMain/` | 샘플 공유 모듈에만 |
| Android Activity / Application | `androidApp/src/main/` | Android 앱 진입점 (AGP 9.0.0+ 필수 분리) |
| 단위 테스트 (common) | `{library}/src/commonTest/` | 플랫폼 독립 테스트 (주력) |
| Android 단위 테스트 | `{library}/src/androidUnitTest/` | JVM 기반 (디바이스 불필요) |
| Android instrumented 테스트 | `{library}/src/androidInstrumentedTest/` | 디바이스/에뮬레이터 필요 |
| Fake (테스트용) | `{library}/src/commonTest/` | 인터페이스의 테스트 구현체 |

### 의존을 추가해도 되는가?

| from → to | 허용? |
|-----------|-------|
| `androidApp` → `{sample}` | O (Android 진입점) |
| `{sample}` → `{library}` | O (소비자 관계) |
| `{library}` → `{sample}` | **X** (라이브러리는 샘플에 의존 금지) |
| `{library}` → `androidApp` | **X** |
| `{library}/commonMain` → 외부 KMP 라이브러리 | O (kotlinx-coroutines 등) |
| `{library}/commonMain` → 플랫폼 전용 라이브러리 | **X** (expect/actual 사용) |
| `{library}/{platform}Main` → 플랫폼 전용 라이브러리 | O |
| `{sample}` → 외부 라이브러리 | O (자유) |

---

## 세부 지침 문서 위치

| 문서 | 읽어야 할 때 |
|------|-------------|
| [docs/api/api-design.md](docs/api/api-design.md) | Public API 추가/변경, 가시성 결정, 네이밍 규칙 확인 시 |
| [docs/api/platform-layer.md](docs/api/platform-layer.md) | expect/actual 패턴, 플랫폼별 구현 변경 시 |
| [docs/module/module-structure.md](docs/module/module-structure.md) | 모듈 역할, 소스셋 구조, 파일 추가 위치 확인 시 |
| [docs/kotlin/kotlin-guide.md](docs/kotlin/kotlin-guide.md) | Kotlin 네이밍, 타입, 이디엄 규칙 확인 시 |
| [docs/compose/compose-guide.md](docs/compose/compose-guide.md) | 라이브러리 Composable 작성 규칙 확인 시 |
| [docs/coroutine/coroutine-guide.md](docs/coroutine/coroutine-guide.md) | 코루틴/Flow 패턴, 디스패처 계약 확인 시 |
| [docs/convention/testing-guide.md](docs/convention/testing-guide.md) | 테스트 작성, 테스트 전략 확인 시 |
| [docs/convention/git-conventions.md](docs/convention/git-conventions.md) | 커밋 메시지, PR 작성 시 |
| [docs/convention/pull-request-template.md](docs/convention/pull-request-template.md) | PR 작성 시 |
| [docs/publishing/publishing-guide.md](docs/publishing/publishing-guide.md) | Maven Central 배포, 버전 관리, build.gradle.kts 변경 시 |

## 문서 운영 규칙
- 새 public API를 추가하면 `docs/api/api-design.md`의 API 카탈로그를 갱신한다.
- 새 expect/actual을 추가하면 `docs/api/platform-layer.md`를 갱신한다.
- 버전을 올리면 `docs/publishing/publishing-guide.md`의 현재 버전을 갱신한다.
- 새 플랫폼 타겟을 추가하면 `docs/module/module-structure.md`를 갱신한다.
