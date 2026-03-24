# API Design Guide

## 가시성 규칙

- 기본 가시성은 `internal`. 소비자가 반드시 필요로 하는 것만 `public`으로 승격한다.
- `public`으로 승격할 때는 KDoc 작성을 필수로 한다.
- 한번 `public`으로 노출한 API는 제거 시 breaking change이므로 신중히 결정한다.
- `@PublishedApi` 사용 시 주의: inline 함수에서만 사용하며, 사실상 public API와 동일하게 취급한다.

## Public API 카탈로그

> 프로젝트별로 아래 테이블을 갱신한다. 현재 라이브러리가 노출하는 모든 public 심볼을 기록한다.

### 데이터 모델

| 클래스 | 종류 | 설명 |
|--------|------|------|
| `MediaItem` | data class | 재생할 미디어 정보 (identifier, url, title, artist, artworkUrl, mimeType, isLive) |
| `PlayerEvent` | data class | 재생 이벤트 스냅샷 (state, positionMillis, durationMillis, bufferedMillis, speed, error) |
| `PlaybackState` | enum | Idle, Buffering, Playing, Paused, Ended, Error |
| `CacheMode` | enum | None, StreamCache, PartialOffline, FullOffline |
| `CachePolicy` | data class | 디스크 캐시 정책 (mode, diskMaxBytes, reservedBytesForOffline, evictOldestFirst) |
| `PreloadPolicy` | data class | 프리로드 정책 (aheadCountInQueue, preloadHeadMillis, wifiOnly, minBatteryPercent) |
| `QueueConfig` | data class | 재생 대기열 구성 (items, startIndex) |
| `CacheInfo` | data class | 항목별 캐시 현황 (itemId, bytesCached, bytesTotal, offlineReady) |

### 인터페이스 및 클래스

| 클래스/인터페이스 | 종류 | 설명 |
|-----------------|------|------|
| `BaseMediaPlayerController` | abstract class | 전체 플레이어 계약 정의 (재생, 탐색, 캐시, 프리로드) |
| `MediaPlayerController` | expect class | 플랫폼별 실제 구현 (Android: ExoPlayer, iOS: AVPlayer) |
| `MediaQueueController` | interface | 대기열 제어 (setQueue, next, previous, current) |
| `BatteryInfoProvider` | interface | 배터리 잔량 조회 (소비자 교체 가능) |
| `NetworkInfoProvider` | interface | Wi-Fi 연결 여부 조회 (소비자 교체 가능) |
| `PlatformBatteryInfoProvider` | expect class | 플랫폼별 배터리 구현 |
| `PlatformNetworkInfoProvider` | expect class | 플랫폼별 네트워크 구현 |
| `MediaPreloader` | class | 대기열 기반 프리로더 (배터리/네트워크 정책 적용) |
| `PlatformMediaPlayer` | object | 초기화 관리 (init, context) |
| `PlatformContext` | expect class | 플랫폼 컨텍스트 (Android: Application, iOS: Unit) |

### Composable

| 함수 | 설명 |
|------|------|
| `PlatformMediaPlayer(modifier, controller, mediaItem, autoPlay, loop, mute)` | 공통 동영상 플레이어 Composable |

### Internal (노출하지 않음)

| 클래스/함수 | 위치 | 설명 |
|-----------|------|------|
| `OrchestratePlayback` | commonMain | 공통 재생 오케스트레이션 Composable (prepare, autoPlay, loop) |
| `AndroidCacheHolder` | androidMain | 프로세스 전역 SimpleCache 관리 (internal object) |
| `IosAssetDownloader` | iosMain | HLS 다운로드 관리 싱글톤 (AVAssetDownloadURLSession) |
| `estimateByteBudgetForHead` | androidMain | 프리로드 바이트 예산 추정 함수 |

---

## 네이밍 컨벤션

| 대상 | 규칙 | 예시 |
|------|------|------|
| 클래스 | 명사 기반 PascalCase | `MediaItem`, `CachePolicy` |
| 함수 | 동사 기반 camelCase | `prepare`, `play`, `seekTo` |
| 상태/이벤트 | 명사 또는 과거분사 | `PlayerEvent`, `PlaybackState` |
| 인터페이스 | 역할 명사 + 접미사 | `{Name}Provider`, `{Name}Controller` |
| expect class | 접두사 `Platform` (provider의 경우) | `Platform{Name}Provider` |
| 팩토리 함수 | PascalCase (생성자와 동일한 형태) | `MyLibrary(config)` |

## 기본값 전략

- 모든 configuration/policy data class는 무인자 생성이 가능해야 한다.

```kotlin
// DO - 소비자가 간단히 사용 가능
data class Config(
    val maxSize: Long = 512L * 1024 * 1024,
    val enabled: Boolean = true,
)

// DON'T - 소비자가 모든 파라미터를 알아야 함
data class Config(
    val maxSize: Long,
    val enabled: Boolean,
)
```

- Boolean 파라미터는 안전하거나 일반적인 쪽을 기본값으로 한다.
- 생성자 파라미터 순서: 필수 → 선택 (with defaults) 순.

## 하위 호환성

| 변경 | Breaking? | 설명 |
|------|-----------|------|
| 선택적 파라미터 추가 (with default) | No | `copy()` 호환 유지 |
| 파라미터 제거 | **Yes** | 기존 호출 코드 깨짐 |
| 파라미터 타입 변경 | **Yes** | 기존 호출 코드 깨짐 |
| 파라미터 순서 변경 | **Yes** | 이름 없는 호출 깨짐 |
| enum 값 추가 | **Yes** | `when` 완전 매칭 깨짐 |
| sealed subclass 추가 | **Yes** | `when` 완전 매칭 깨짐 |
| interface에 default 메서드 추가 | No | 기존 구현체 유지 |
| abstract 메서드 추가 | **Yes** | 기존 구현체 깨짐 |
| 반환 타입 확장 (서브타입) | No | 기존 코드 호환 |
| 반환 타입 축소 (슈퍼타입) | **Yes** | 기존 코드 깨짐 |

### Breaking Change 회피 전략

- 확장이 예상되는 타입은 `enum` 대신 `sealed interface` 사용 검토
- interface에 새 메서드 추가 시 `default` 구현 제공
- Binary Compatibility Validator (`kotlinx-binary-compatibility-validator`) 도입 검토

## KDoc 요구사항

- 모든 public 클래스: 클래스 설명 + `@property` (data class), `@param` (생성자)
- 모든 public 함수: 함수 설명 + `@param` + `@return` + `@throws`
- 주요 진입점에는 코드 예시 포함:
  ```kotlin
  /**
   * 미디어 플레이어를 생성합니다.
   *
   * ```kotlin
   * val player = MediaPlayer()
   * player.prepare(item)
   * player.play()
   * ```
   *
   * @param config 플레이어 설정
   */
  ```
- internal 클래스/함수: KDoc 선택사항이나, 복잡한 로직에는 권장
