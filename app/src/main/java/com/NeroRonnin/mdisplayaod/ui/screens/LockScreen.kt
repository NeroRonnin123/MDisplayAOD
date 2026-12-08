

package com.NeroRonnin.mdisplayaod.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.NeroRonnin.mdisplayaod.ui.components.AlbumArt
import com.NeroRonnin.mdisplayaod.ui.components.Clock
import com.NeroRonnin.mdisplayaod.ui.components.DateText
import com.NeroRonnin.mdisplayaod.ui.components.PlayerControls
import com.NeroRonnin.mdisplayaod.ui.components.SongInfo
import com.NeroRonnin.mdisplayaod.viewmodel.LockScreenViewModel
import android.app.Activity
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import android.util.Log
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import com.NeroRonnin.mdisplayaod.util.ArtworkColorExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.NeroRonnin.mdisplayaod.data.MusicPreferences

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import com.NeroRonnin.mdisplayaod.ui.components.WhatsAppNotificationCard


@Composable
fun LockScreen() {



    val context = LocalContext.current

    val activity = context as? Activity
    val lockScreenViewModel: LockScreenViewModel = viewModel()
    val song by lockScreenViewModel.song.collectAsState()
    val hasMedia =
        song.title != "Sin reproducción"
    val notifications by lockScreenViewModel.notifications.collectAsState()
    var automaticClockColor by remember {
        mutableStateOf(Color.White)
    }

    var automaticTitleColor by remember {
        mutableStateOf(Color.White)
    }

    var automaticControlsColor by remember {
        mutableStateOf(Color.White)
    }

    var notificationsExpanded by remember {
        mutableStateOf(false)
    }

    val showTitle =
        MusicPreferences.getShowTitle(context)

    val showArtist =
        MusicPreferences.getShowArtist(context)

    val showControls =
        MusicPreferences.getShowControls(context)

    val musicPosition =
        MusicPreferences.getMusicPosition(context)

    val controlsColorMode =
        MusicPreferences.getControlsColorMode(context)

    val titleColorMode =
        MusicPreferences.getTitleColorMode(context)

    val titleColor =
        if (titleColorMode == "automatic") {
            automaticTitleColor
        } else {
            Color.White
        }

    val controlsColor =
        if (controlsColorMode == "automatic") {
            automaticControlsColor
        } else {
            Color.White
        }

    val showSongInfo =
        showTitle || showArtist

    LaunchedEffect(song.albumArt) {

        val bitmap = song.albumArt

        if (bitmap != null) {

            val palette =
                withContext(Dispatchers.Default) {
                    ArtworkColorExtractor.extractPalette(bitmap)
                }

            automaticClockColor =
                Color(palette.primary)

            automaticTitleColor =
                Color(palette.title)

            automaticControlsColor =
                Color(palette.controls)

        } else {

            automaticClockColor = Color.White
            automaticTitleColor = Color.White
            automaticControlsColor = Color.White
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {

                var totalDrag = 0f

                detectVerticalDragGestures(
                    onDragStart = {
                        totalDrag = 0f
                    },

                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        totalDrag += dragAmount
                    },

                    onDragEnd = {

                        if (totalDrag < -150f) {
                            Log.d(
                                "MDisplayAOD_GESTURE",
                                "Swipe arriba detectado"
                            )

                            activity?.finish()
                        }

                        totalDrag = 0f
                    },

                    onDragCancel = {
                        totalDrag = 0f
                    }
                )
            }
    ) {

        // CAPA 1 - Portada
        AlbumArt(song)


        // CAPA 2 - Blur
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
        )

        // CAPA 3 - Reloj y fecha
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Clock(
                automaticColor = automaticClockColor
            )

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            DateText()
        }


// CAPA 4 - Música
        if (hasMedia && (showSongInfo || showControls)) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = 120.dp,
                        bottom = 120.dp
                    )
                    .offset(
                        y = if (musicPosition == "center") {
                            150.dp
                        } else {
                            0.dp
                        }
                    ),
                verticalArrangement =
                    when (musicPosition) {
                        "top" -> Arrangement.Top
                        "bottom" -> Arrangement.Bottom
                        else -> Arrangement.Center
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                if (showSongInfo) {
                    SongInfo(
                        song = song,
                        titleColor = titleColor
                    )
                }

                if (showControls) {

                    if (showSongInfo) {
                        Spacer(
                            modifier = Modifier.height(32.dp)
                        )
                    }

                    PlayerControls(
                        isPlaying = song.isPlaying,
                        controlColor = controlsColor,
                        onPrevious = {
                            lockScreenViewModel.previous()
                        },
                        onPlayPause = {
                            lockScreenViewModel.playPause()
                        },
                        onNext = {
                            lockScreenViewModel.next()
                        }
                    )
                }
            }
        }

        // CAPA 5 - Notificaciones
        if (notifications.isNotEmpty()) {

            val visibleNotifications = if (notificationsExpanded) {
                notifications.take(3)
            } else {
                notifications.take(1)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = 35.dp,
                        start = 20.dp,
                        end = 20.dp
                    ),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                visibleNotifications.forEach { notification ->

                    WhatsAppNotificationCard(
                        notification = notification,
                        extraCount = if (!notificationsExpanded) {
                            (notifications.size - 1).coerceAtLeast(0)
                        } else {
                            0
                        },
                        expanded = notificationsExpanded,
                        onClick = {
                            notificationsExpanded = !notificationsExpanded
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}
