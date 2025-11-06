package com.biggates.mediaplayer.player

import android.app.Application
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.util.UnstableApi

/**
 * Android 실제 구현: Media3 PlayerView 를 AndroidView 로 렌더링합니다.
 *
 * @param controller 공통 컨트롤러(내부적으로 ExoPlayer 사용)
 * @param mediaItem 재생할 항목
 * @param autoPlay 자동 재생 여부
 * @param loop 반복 여부
 * @param mute 음소거 여부
 * @param modifier 컴포즈 수정자
 */
@OptIn(UnstableApi::class)
@Composable
actual fun PlatformMediaPlayer(
    modifier: Modifier,
    controller: MediaPlayerController,
    mediaItem: MediaItem,
    autoPlay: Boolean,
    loop: Boolean,
    mute: Boolean,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    controller.play()
                }

                Lifecycle.Event.ON_STOP -> {
                    controller.pause()
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // 실제 비디오 뷰 렌더링
    AndroidView(
        modifier = modifier,
        factory = {
            val view = TextureView(context).apply {
                // 마지막 프레임 유지 시 잔상/검정 최소화
                isOpaque = false
                // 컨트롤러 내부의 ExoPlayer에 이 TextureView를 붙임
            }
            controller.attachTo(view)
            view
        },
        update = {
            controller.attachTo(it)
            controller.setRepeatAll(loop)
        },
        onRelease = {
            controller.stop(true)
        }
    )

    // 공통 재생 오케스트레이션
    OrchestratePlayback(
        controller = controller,
        mediaItem = mediaItem,
        autoPlay = autoPlay,
        loop = loop,
        mute = mute
    )
}

actual typealias PlatformContext = Application