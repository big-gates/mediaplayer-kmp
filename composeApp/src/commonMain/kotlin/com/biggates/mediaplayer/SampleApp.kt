package com.biggates.mediaplayer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.biggates.mediaplayer.player.MediaItem
import com.biggates.mediaplayer.player.MediaPlayerController
import com.biggates.mediaplayer.player.PlatformMediaPlayer
import com.biggates.mediaplayer.player.PlaybackState
import org.jetbrains.compose.ui.tooling.preview.Preview

import mediaplayer.composeapp.generated.resources.Res

@Composable
@Preview
fun SampleApp() {
    MaterialTheme {
        val controller = remember { MediaPlayerController() }
        val event by controller.events.collectAsStateWithLifecycle()

        val url = Res.getUri("files/permission_notification.mov")
        val mediaItem = remember {
            MediaItem(
                identifier = "onboarding_hls",
                url = url,
                title = "Onboarding Intro"
            )
        }

        LaunchedEffect(mediaItem.identifier) {
            controller.prepare(mediaItem)
            controller.play()
        }


        // 비디오 종료되면 오버레이 시작
        var showOverlay by remember { mutableStateOf(false) }
        LaunchedEffect(event.state) {
            if (event.state == PlaybackState.Ended && !showOverlay) showOverlay = true
        }

        // 오버레이(카드) 애니메이션 상태 관리: 종료 시 버튼 보여주기
        val overlayState = remember { MutableTransitionState(false) }
        LaunchedEffect(showOverlay) {
            overlayState.targetState = showOverlay
        }

        var showButton by remember { mutableStateOf(false) }
        LaunchedEffect(overlayState.currentState, overlayState.isIdle) {
            // overlay가 "보이는 상태"로 전환 완료되었고 애니메이션이 멈췄을 때
            if (overlayState.isIdle && overlayState.currentState) {
                showButton = true
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {

            PlatformMediaPlayer(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.1f),
                controller = controller,
                mediaItem = mediaItem,
                autoPlay = true,
                loop = false,
                mute = true,
            )

            AnimatedVisibility(
                visibleState = overlayState,
                enter = slideInVertically(
                    animationSpec = tween(450),
                    initialOffsetY = { fullHeight -> -fullHeight }
                ) + fadeIn(animationSpec = tween(300)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .statusBarsPadding()
            ) {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .height(80.dp)
                        .align(Alignment.TopCenter),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "자녀가 특정 장소에 도착했을때\n알림을 받으려면 권한이 필요해요",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textAlign = TextAlign.Center
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            AnimatedVisibility(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .navigationBarsPadding(),
                visible = showButton,
                enter = slideInVertically(
                    animationSpec = tween(350),
                    initialOffsetY = { full -> full }
                ) + fadeIn(animationSpec = tween(250)),
            ) {
                Button(
                    onClick = { },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
                ) {
                    Text("알림 권한 허용하기")
                }
            }
        }
    }
}