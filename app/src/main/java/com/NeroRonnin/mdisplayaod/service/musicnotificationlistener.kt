package com.NeroRonnin.mdisplayaod.service

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.NeroRonnin.mdisplayaod.data.MusicRepository
import android.app.Notification
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import com.NeroRonnin.mdisplayaod.data.NotificationRepository
import com.NeroRonnin.mdisplayaod.model.NotificationItem




class MusicNotificationListener : NotificationListenerService() {

    companion object {
        private const val TAG = "MDisplayAOD_MUSIC"
        private const val SPOTIFY_PACKAGE = "com.spotify.music"

        private const val WHATSAPP_PACKAGE = "com.whatsapp"

        // En la prueba real MediaSession llegó 27 ms
        // después de la notificación.
        private const val FALLBACK_GRACE_MS = 100L

    }

    private val handler =
        Handler(Looper.getMainLooper())

    private var pendingFallback: Runnable? = null


    override fun onListenerConnected() {
        super.onListenerConnected()

        Log.d(
            TAG,
            "NotificationListener conectado"
        )

        MediaSessionHelper.syncCurrentSession(this)

        activeNotifications
            ?.firstOrNull {
                it.packageName == SPOTIFY_PACKAGE
            }
            ?.let { sbn ->
                procesarArtworkSpotify(sbn)
            }

        activeNotifications
            ?.filter { it.packageName == WHATSAPP_PACKAGE }
            ?.forEach { sbn ->
                procesarNotificacionWhatsApp(sbn)
            }
    }


    override fun onListenerDisconnected() {
        super.onListenerDisconnected()

        cancelarFallbackPendiente()

        Log.d(
            TAG,
            "NotificationListener desconectado"
        )
    }


    override fun onNotificationPosted(
        sbn: StatusBarNotification?
    ) {
        super.onNotificationPosted(sbn)

        if (sbn == null) return

        when (sbn.packageName) {

            SPOTIFY_PACKAGE -> {
                procesarArtworkSpotify(sbn)
            }

            WHATSAPP_PACKAGE -> {
                procesarNotificacionWhatsApp(sbn)
            }
        }
    }


    private fun procesarArtworkSpotify(
        sbn: StatusBarNotification
    ) {

        val extras =
            sbn.notification.extras

        val title =
            extras.getCharSequence(
                "android.title"
            )?.toString()

        val artist =
            extras.getCharSequence(
                "android.text"
            )?.toString()


        @Suppress("DEPRECATION")
        val artworkIcon =
            extras.getParcelable(
                "android.largeIcon"
            ) as? Icon
                ?: return


        val bitmap =
            try {

                (artworkIcon.loadDrawable(this) as? BitmapDrawable)
                    ?.bitmap

            } catch (e: Exception) {

                Log.e(
                    TAG,
                    "Error recuperando artwork Spotify",
                    e
                )

                null
            }
                ?: return


        programarFallback(
            bitmap = bitmap,
            title = title,
            artist = artist
        )
    }


    override fun onNotificationRemoved(
        sbn: StatusBarNotification?
    ) {
        super.onNotificationRemoved(sbn)

        if (sbn?.packageName == WHATSAPP_PACKAGE) {
            NotificationRepository.remove(sbn.key)

            Log.d(
                TAG,
                "Notificación WhatsApp eliminada: ${sbn.key}"
            )
        }
    }

    private fun programarFallback(
        bitmap: Bitmap,
        title: String?,
        artist: String?
    ) {

        /*
         * Si MediaSession ya tiene portada para esta canción,
         * ni siquiera programamos el fallback.
         */
        if (
            MusicRepository.hasMediaSessionArtwork(
                title = title,
                artist = artist
            )
        ) {

            Log.d(
                TAG,
                "Fallback ignorado: MediaSession ya tiene artwork | $title"
            )

            return
        }


        /*
         * Spotify publica muchas actualizaciones de la misma
         * notificación. Solo queremos un fallback pendiente.
         */
        cancelarFallbackPendiente()


        val runnable = Runnable {

            /*
             * Durante los 100 ms MediaSession pudo conseguir
             * la portada buena.
             */
            if (
                MusicRepository.hasMediaSessionArtwork(
                    title = title,
                    artist = artist
                )
            ) {

                Log.d(
                    TAG,
                    "Fallback cancelado: MediaSession ganó | $title"
                )

                pendingFallback = null
                return@Runnable
            }


            /*
             * updateAlbumArtFromNotification también verifica
             * que title/artist sigan correspondiendo a la
             * canción actual.
             */
            MusicRepository.updateAlbumArtFromNotification(
                albumArt = bitmap,
                title = title,
                artist = artist
            )


            Log.d(
                TAG,
                "Fallback ejecutado después de gracia | $title"
            )

            pendingFallback = null
        }


        pendingFallback = runnable

        handler.postDelayed(
            runnable,
            FALLBACK_GRACE_MS
        )
    }


    private fun cancelarFallbackPendiente() {

        pendingFallback?.let {
            handler.removeCallbacks(it)
        }

        pendingFallback = null
    }

    private fun procesarNotificacionWhatsApp(
        sbn: StatusBarNotification
    ) {
        val notification = sbn.notification
        val extras = notification.extras

        val title = extras
            .getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()
            .orEmpty()

        val message = (
                extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                    ?: extras.getCharSequence(Notification.EXTRA_TEXT)
                    ?: extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)
                )?.toString().orEmpty()

        Log.d(
            TAG,
            """
    WhatsApp DEBUG
    Key: ${sbn.key}
    GroupKey: ${sbn.groupKey}
    IsGroup: ${sbn.isGroup}
    Flags: ${notification.flags}
    Category: ${notification.category}
    Title: ${extras.getCharSequence(Notification.EXTRA_TITLE)}
    Text: ${extras.getCharSequence(Notification.EXTRA_TEXT)}
    """.trimIndent()
        )

        if (title.isBlank() && message.isBlank()) {
            Log.d(TAG, "WhatsApp ignorado: notificación sin contenido")
            return
        }

        val appIcon = obtenerIconoAplicacion(sbn.packageName)

        val item = NotificationItem(
            id = sbn.key,
            appName = "WhatsApp",
            title = title,
            message = message,
            appIcon = appIcon,
            timestamp = sbn.postTime
        )

        NotificationRepository.addOrUpdate(item)

        Log.d(
            TAG,
            "WhatsApp recibido | Remitente: $title | Mensaje: $message"
        )
    }

    private fun obtenerIconoAplicacion(
        packageName: String
    ): Bitmap? {
        return try {
            val drawable = packageManager.getApplicationIcon(packageName)
            drawableToBitmap(drawable)
        } catch (e: Exception) {
            Log.e(TAG, "Error obteniendo icono de $packageName", e)
            null
        }
    }

    private fun drawableToBitmap(
        drawable: Drawable
    ): Bitmap {
        val width = drawable.intrinsicWidth
            .takeIf { it > 0 } ?: 96

        val height = drawable.intrinsicHeight
            .takeIf { it > 0 } ?: 96

        val bitmap = Bitmap.createBitmap(
            width,
            height,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(bitmap)

        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)

        return bitmap
    }
}