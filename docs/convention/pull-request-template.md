# Pull Request Template

PR 작성 시 아래 템플릿을 사용한다:

```markdown
## Summary
- 변경 사항 요약 (1-3개 bullet point)

## Motivation
- 이 변경이 필요한 이유 (이슈 링크, 배경 설명)

## Changes
- 구체적인 변경 내용 나열

## Breaking Changes
- [ ] 이 PR에 breaking change가 포함되어 있습니다
  - (있다면 상세 설명 및 마이그레이션 가이드)

## API Changes (해당 시)
- 추가된 public API:
  - `fun newMethod(param: Type): ReturnType`
- 변경된 public API:
  - `fun oldMethod(param: Type)` → `fun oldMethod(param: Type, newParam: Type = default)`
- 제거된 public API:
  - `fun removedMethod()` (대체: `newMethod()`)

## Test Plan
- [ ] commonTest 통과
- [ ] Android 빌드 성공
- [ ] iOS 빌드 성공
- [ ] 샘플 앱 실행 확인
- [ ] 새 public API에 대한 테스트 추가

## Version
- [ ] 이 변경에 맞는 버전 bump가 필요합니다
  - patch / minor / major: {선택}
```

## PR 리뷰 체크리스트

리뷰어는 다음 항목을 확인한다:

### API 변경 시
- [ ] 가시성이 적절한가? (불필요하게 `public`이 아닌가?)
- [ ] KDoc이 작성되었는가?
- [ ] 기본값이 sensible한가?
- [ ] 하위 호환성이 유지되는가? (breaking이면 명시되었는가?)
- [ ] API 카탈로그(`docs/api/api-design.md`)가 갱신되었는가?

### 플랫폼 변경 시
- [ ] 모든 타겟 플랫폼에 actual 구현이 있는가?
- [ ] 플랫폼 전용 API가 최소화되었는가?
- [ ] `docs/api/platform-layer.md`가 갱신되었는가?

### 공통
- [ ] 테스트가 추가/갱신되었는가?
- [ ] 금지 패턴이 사용되지 않았는가? (`!!`, `var`, `GlobalScope` 등)
- [ ] 샘플 앱에 사용 예시가 추가되었는가? (새 기능의 경우)
