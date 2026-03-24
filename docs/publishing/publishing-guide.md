# Publishing Guide

## Maven 좌표

| 항목 | 값 |
|------|-----|
| groupId | `{groupId}` (예: `io.github.{org}`) |
| artifactId | `{artifactId}` |
| version | `{version}` (현재) |

> 소비자 설치:
> ```kotlin
> implementation("{groupId}:{artifactId}:{version}")
> ```

## groupId 규칙

Maven Central에 배포하려면 groupId가 소유한 도메인과 일치해야 한다:

| 소유 | groupId | 예시 |
|------|---------|------|
| 개인 도메인 | `com.example` | `com.mycompany.library` |
| GitHub Organization | `io.github.{org}` | `io.github.my-org` |
| GitHub 개인 | `io.github.{username}` | `io.github.johndoe` |

> **주의**: Maven groupId에는 하이픈(`-`)을 사용할 수 있지만, Kotlin 패키지명에는 사용할 수 없다.
> groupId와 패키지명은 독립적이므로 반드시 일치할 필요는 없다.

## 플러그인 설정

```kotlin
// build.gradle.kts
plugins {
    id("com.vanniktech.maven.publish") version "{version}"
}

mavenPublishing {
    publishToMavenCentral()

    val isLocalPublish = gradle.startParameter.taskNames.any {
        it.contains("publishToMavenLocal")
    }
    if (!isLocalPublish) {
        signAllPublications()
    }

    coordinates(
        groupId = "{groupId}",
        artifactId = "{artifactId}",
        version = "{version}",
    )

    pom {
        name = "{Library Name}"
        description = "{Library Description}"
        inceptionYear = "{year}"
        url = "https://github.com/{org}/{repo}"

        licenses {
            license {
                name = "The Apache License, Version 2.0"
                url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
            }
        }

        developers {
            developer {
                id = "{developer-id}"
                name = "{Developer Name}"
                email = "{email}"
                url = "https://github.com/{developer-id}"
            }
        }

        scm {
            url = "https://github.com/{org}/{repo}"
            connection = "scm:git:https://github.com/{org}/{repo}.git"
            developerConnection = "scm:git:ssh://git@github.com/{org}/{repo}.git"
        }
    }
}
```

## 배포 워크플로우

### 로컬 배포 (테스트용)

```bash
./gradlew :{library}:publishToMavenLocal
```

- GPG 서명을 건너뛴다 (`isLocalPublish` 감지).
- `~/.m2/repository/{groupId-path}/{artifactId}/` 에서 결과 확인.
- 소비자 프로젝트에서 `mavenLocal()` 추가 후 테스트.

### Maven Central 배포

```bash
./gradlew :{library}:publish
```

- GPG 서명 필수 (`signAllPublications()`).
- 환경변수 또는 `gradle.properties`에 설정:

| 키 | 설명 |
|----|------|
| `mavenCentralUsername` | Sonatype OSSRH 사용자명 |
| `mavenCentralPassword` | Sonatype OSSRH 비밀번호 |
| `signing.keyId` | GPG 키 ID (마지막 8자리) |
| `signing.password` | GPG 키 비밀번호 |
| `signing.secretKeyRingFile` | GPG 비밀키 파일 경로 |

## SemVer 전략

`MAJOR.MINOR.PATCH`

### Pre-1.0 (초기 개발)

- `0.x.y`에서는 minor bump에 breaking change를 허용한다.
- patch는 버그 수정에만 사용한다.
- API가 안정화되면 `1.0.0`을 릴리즈한다.

### Post-1.0 (안정 릴리즈)

| 변경 종류 | 버전 bump | 예시 |
|----------|-----------|------|
| Breaking change | **MAJOR** | 1.0.0 → 2.0.0 |
| 새 기능 (하위 호환) | MINOR | 1.0.0 → 1.1.0 |
| 버그 수정 | PATCH | 1.0.0 → 1.0.1 |

## 버전 변경 위치

`{library}/build.gradle.kts`의 `coordinates()` 블록:

```kotlin
coordinates(
    groupId = "{groupId}",
    artifactId = "{artifactId}",
    version = "{version}",  // ← 여기를 변경
)
```

## 릴리즈 체크리스트

1. [ ] 모든 테스트 통과 (`./gradlew :{library}:allTests`)
2. [ ] 샘플 앱 빌드 성공 (`./gradlew :{sample}:assembleDebug`)
3. [ ] 버전 번호 업데이트 (`build.gradle.kts`)
4. [ ] CHANGELOG 갱신 또는 GitHub Release Notes 작성
5. [ ] `publishToMavenLocal`로 로컬 검증
6. [ ] `publish`로 Maven Central 배포
7. [ ] GitHub Release + 태그 생성 (`v{version}`)
8. [ ] README의 설치 가이드 버전 갱신
9. [ ] 다음 개발 버전으로 bump (예: `0.2.0-SNAPSHOT`, 선택)

## 라이선스

프로젝트에 적합한 라이선스를 선택한다:

| 라이선스 | 특징 |
|---------|------|
| Apache 2.0 | 특허 보호, 상업적 사용 허용. 오픈소스 라이브러리에 가장 일반적 |
| MIT | 가장 관대. 짧고 간단 |
| BSD 2-Clause | MIT와 유사하나 재배포 조건 약간 다름 |

- `LICENSE` 파일을 프로젝트 루트에 배치한다.
- POM의 `licenses` 섹션에 동일한 라이선스를 명시한다.
