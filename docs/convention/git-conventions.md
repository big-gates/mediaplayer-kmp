# Git Conventions

## 커밋 메시지 형식

Conventional Commits를 따른다:

```
<type>(<scope>): <description>

[optional body]

[optional footer]
```

### Type

| Type | 설명 |
|------|------|
| `feat` | 새 기능 추가 |
| `fix` | 버그 수정 |
| `refactor` | 기능 변경 없는 코드 개선 |
| `docs` | 문서 추가/수정 |
| `test` | 테스트 추가/수정 |
| `build` | 빌드 설정, 의존성 변경 |
| `chore` | 기타 (CI, 도구 설정 등) |
| `perf` | 성능 개선 |

### Scope

| Scope | 대상 |
|-------|------|
| `api` | Public API 변경 (commonMain) |
| `android` | Android 플랫폼 구현 |
| `ios` | iOS 플랫폼 구현 |
| `common` | 공통 내부 로직 |
| `sample` | 샘플 앱 |
| `publish` | 배포 설정 (build.gradle.kts, 버전) |
| `ci` | CI/CD 파이프라인 |
| `deps` | 의존성 업데이트 |

### 예시

```
feat(api): {Model}에 {field} 필드 추가
fix(ios): AVPlayer prepare 시 메모리 누수 수정
refactor(android): 캐시 로직 분리
build(publish): groupId를 io.github.{org}로 변경
docs: API design guide 추가
test(common): {Class} 조건 분기 테스트 추가
perf(android): 캐시 조회 성능 개선
```

## Breaking Change 표기

```
feat(api)!: {Type}을 sealed interface로 변경

BREAKING CHANGE: {Type}이 enum에서 sealed interface로 변경되어
기존 when 분기문에 else 절 추가가 필요합니다.
```

- 타입 뒤에 `!`를 붙이고, footer에 `BREAKING CHANGE:` 설명을 추가한다.
- 소비자에게 미치는 영향과 마이그레이션 방법을 명시한다.

## 브랜치 전략

| 브랜치 | 용도 |
|--------|------|
| `main` | 안정 브랜치. Maven Central 릴리즈 기준 |
| `develop` | 개발 통합 브랜치 (선택) |
| `feat/*` | 기능 개발 |
| `fix/*` | 버그 수정 |
| `refactor/*` | 리팩토링 |
| `release/*` | 릴리즈 준비 (선택) |

## 태그 전략

```
v{MAJOR}.{MINOR}.{PATCH}
```

- 릴리즈 시 `v0.1.0`, `v1.0.0` 형태로 태그를 생성한다.
- 태그는 Maven Central에 배포된 버전과 1:1 대응한다.
