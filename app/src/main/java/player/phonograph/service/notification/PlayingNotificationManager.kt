/*
 * Copyright (c) 2022 chr_56
 */

package player.phonograph.service.notification

import coil.request.Disposable
import player.phonograph.R
import player.phonograph.foundation.permission.checkNotificationPermission
import player.phonograph.model.Song
import player.phonograph.model.notification.NotificationAction
import player.phonograph.model.notification.NotificationActionsConfig
import player.phonograph.model.service.ACTION_QUIT_BY_NOTIFICATION
import player.phonograph.model.service.MusicServiceStatus
import player.phonograph.model.service.PlayerState.PAUSED
import player.phonograph.model.service.PlayerState.PLAYING
import player.phonograph.model.service.PlayerState.PREPARING
import player.phonograph.model.service.PlayerState.STOPPED
import player.phonograph.service.MusicService
import player.phonograph.service.ServiceComponent
import player.phonograph.settings.Keys
import player.phonograph.settings.SettingsObserver
import player.phonograph.ui.modules.auxiliary.NotificationSplashActivity
import player.phonograph.ui.resource.Icons
import player.phonograph.ui.resource.Texts
import player.phonograph.ui.theme.getTintedDrawable
import player.phonograph.ui.theme.secondaryTextColorOn
import player.phonograph.ui.theme.textColorOn
import androidx.annotation.LayoutRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.Action
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.media.app.NotificationCompat.MediaStyle
import android.app.Notification
import android.app.PendingIntent
import android.app.Service.STOP_FOREGROUND_DETACH
import android.app.Service.STOP_FOREGROUND_REMOVE
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.Build.VERSION.SDK_INT
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

class PlayingNotificationManager : ServiceComponent {
    override var created: Boolean = false

    private var _service: MusicService? = null
    private val service: MusicService get() = _service!!

    private lateinit var notificationManager: NotificationManagerCompat

    private lateinit var settingsObserver: SettingsObserver

    private var classicNotification: Boolean = false
    private var coloredNotification: Boolean = true
    private var useNotificationLargeIconOnAndroid11Plus: Boolean = false

    private var actionsConfig: NotificationActionsConfig? = null

    var persistent: Boolean = false
        private set

    private var implementation: Implementation? = null

    private var channelCreated: Boolean = false

    override fun onCreate(musicService: MusicService) {
        _service = musicService


        notificationManager = NotificationManagerCompat.from(musicService)

        val channel: NotificationChannelCompat? =
            notificationManager.getNotificationChannelCompat(NOTIFICATION_CHANNEL_ID)
        if (!channelCreated || channel == null) {
            notificationManager.createNotificationChannel(
                NotificationChannelCompat.Builder(NOTIFICATION_CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName(musicService.getString(R.string.notification_playing_name))
                    .setDescription(musicService.getString(R.string.notification_playing_description))
                    .setLightsEnabled(false)
                    .setVibrationEnabled(false)
                    .build()
            )
            channelCreated = true
        }

        settingsObserver = SettingsObserver(service, service.coroutineScope)
        useNotificationLargeIconOnAndroid11Plus =
            settingsObserver.blocking(Keys.useNotificationLargeIconOnAndroid11Plus)

        settingsObserver.collect(Keys.classicNotification) { value ->
            classicNotification = value
            implementation = if (value) ClassicNotification() else MediaStyleNotification()
        }
        settingsObserver.collect(Keys.coloredNotification) { value ->
            coloredNotification = value
        }
        settingsObserver.collect(Keys.useNotificationLargeIconOnAndroid11Plus) { value ->
            service.coroutineScope.launch(Dispatchers.Main) {
                val changed = useNotificationLargeIconOnAndroid11Plus != value
                useNotificationLargeIconOnAndroid11Plus = value
                if (changed && SDK_INT >= VERSION_SET_COVER_USING_METADATA &&
                    created && lastSong != null && implementation is MediaStyleNotification
                ) {
                    updateNotification(
                        service.queueManager.currentSong,
                        service.statusForNotification,
                        force = true
                    )
                }
            }
        }
        settingsObserver.collect(Keys.notificationActions) { config ->
            actionsConfig = config
        }
        settingsObserver.collect(Keys.persistentPlaybackNotification) { value ->
            persistent = value
            while (implementation == null) yield()
            if (value) { //todo
                updateNotification(service.queueManager.currentSong, service.statusForNotification)
            }
        }

        implementation = if (classicNotification) ClassicNotification() else MediaStyleNotification()

        created = true
    }

    override fun onDestroy(musicService: MusicService) {
        (implementation as? MediaStyleNotification)?.invalidateCoverLoad()
        request?.dispose()
        removeNotification()
        created = false
        implementation = null
        _service = null
    }


    private fun notificationBuilder(context: Context): NotificationCompat.Builder =
        NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(clickPendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)

    private var lastSong: Song? = null
    private var lastServiceStatus: MusicServiceStatus? = null

    /**
     * Coalesce rapid update requests (e.g. fast track skipping) so only the latest state is
     * posted. Posting per skipped track can hit the system notification enqueue rate limit.
     */
    fun updateNotification(song: Song?, status: MusicServiceStatus, force: Boolean = false) {
        if (song != lastSong) {
            (implementation as? MediaStyleNotification)?.invalidateCoverLoad()
        }
        pendingNotificationUpdate?.let { notificationUpdateHandler.removeCallbacks(it) }
        pendingForceUpdate = pendingForceUpdate || force
        val update = Runnable {
            pendingNotificationUpdate = null
            val forceNow = pendingForceUpdate
            pendingForceUpdate = false
            updateNotificationNow(song, status, forceNow)
        }
        pendingNotificationUpdate = update
        notificationUpdateHandler.postDelayed(update, NOTIFICATION_UPDATE_DEBOUNCE_MS)
    }

    private fun updateNotificationNow(song: Song?, status: MusicServiceStatus, force: Boolean) {
        if (song != null) {
            if (force || song != lastSong || status != lastServiceStatus) {
                val actions = actionsConfig ?: settingsObserver.blocking(Keys.notificationActions)
                // Only update notification for actual changes
                lastSong = song
                lastServiceStatus = status
                implementation?.update(song, status, actions)
            }
        } else {
            if (persistent) {
                val actions = actionsConfig ?: settingsObserver.blocking(Keys.notificationActions)
                implementation?.empty(status, actions)
            } else {
                removeNotification()
            }
        }
    }

    @Synchronized
    private fun postNotification(notification: Notification) {
        if (!checkNotificationPermission(service)) {
            val message = service.getString(R.string.msg_notification_is_disabled)
            Log.e("Phonograph", message)
            try {
                Toast.makeText(service, message, Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
            }
        }
        when (persistent) {
            true  -> service.startForeground(NOTIFICATION_ID, notification)

            false -> {
                if (service.isDestroyed) {
                    // service stopped
                    removeNotification()
                } else {
                    when (service.playerState) {
                        PLAYING, PAUSED    -> service.startForeground(NOTIFICATION_ID, notification)
                        STOPPED, PREPARING -> {
                            notificationManager.notify(NOTIFICATION_ID, notification)
                            service.stopForeground(STOP_FOREGROUND_DETACH)
                        }
                    }
                }
            }
        }
    }

    fun cancelNotification() {
        if (!persistent) removeNotification()
    }

    @Synchronized
    private fun removeNotification() {
        pendingNotificationUpdate?.let { notificationUpdateHandler.removeCallbacks(it) }
        pendingNotificationUpdate = null
        pendingForceUpdate = false
        service.stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(NOTIFICATION_ID)
    }

    //region Impl

    internal interface Implementation {
        fun update(song: Song, status: MusicServiceStatus, config: NotificationActionsConfig)
        fun empty(status: MusicServiceStatus, config: NotificationActionsConfig)
    }

    /** Disposable ImageRequest for Cover Art **/
    private var request: Disposable? = null

    private val notificationUpdateHandler = Handler(Looper.getMainLooper())
    private var pendingNotificationUpdate: Runnable? = null
    private var pendingForceUpdate: Boolean = false

    /**
     * Modern Notification with [MediaStyle], requiring API 24
     */
    inner class MediaStyleNotification : Implementation {

        private fun mediaStyle(): MediaStyle =
            MediaStyle().setMediaSession(service.mediaSession.sessionToken)

        private var cachedSong: Song? = null
        private var cachedBitmap: Bitmap? = null
        private var cachedPaletteColor: Int = -1
        private var loadGeneration: Int = 0

        fun invalidateCoverLoad() {
            loadGeneration++
            request?.dispose()
        }

        override fun update(song: Song, status: MusicServiceStatus, config: NotificationActionsConfig) {
            val notificationBuilder = prepareNotification(
                builder = notificationBuilder(service),
                title = song.title,
                content = song.artistName,
                subText = song.albumName,
                config = config,
                status = status,
            )

            // AOSP reads the artwork from MediaSession metadata on API 30+, but some OEM
            // system UIs only use the notification large icon.
            val useLargeIcon = SDK_INT < VERSION_SET_COVER_USING_METADATA ||
                    useNotificationLargeIconOnAndroid11Plus

            val cachedEntry =
                if (useLargeIcon && cachedSong != song) service.coverLoader.getCacheEntry(song.id) else null

            if (useLargeIcon) {
                when {
                    cachedSong == song -> prepareNotificationImages(
                        notificationBuilder,
                        cachedBitmap,
                        cachedPaletteColor,
                    )

                    cachedEntry != null -> {
                        prepareNotificationImages(
                            notificationBuilder,
                            cachedEntry.bitmap,
                            cachedEntry.paletteColor,
                        )
                        this.cachedSong = song
                        this.cachedBitmap = cachedEntry.bitmap
                        this.cachedPaletteColor = cachedEntry.paletteColor
                    }
                }
            }

            postNotification(notificationBuilder.build())

            request?.dispose()
            val generation = ++loadGeneration
            if (useLargeIcon && cachedSong != song) {
                request = service.coverLoader.load(song) load@{ bitmap: Bitmap?, paletteColor: Int ->
                    if (generation != loadGeneration) return@load
                    if (bitmap != null) {
                        prepareNotificationImages(notificationBuilder, bitmap, paletteColor)
                        postNotification(notificationBuilder.build())

                        this.cachedSong = song
                        this.cachedBitmap = bitmap
                        this.cachedPaletteColor = paletteColor
                    }
                }
            }
        }

        /**
         * prepare notification
         */
        private fun prepareNotification(
            builder: NotificationCompat.Builder,
            title: String,
            content: String?,
            subText: String?,
            config: NotificationActionsConfig,
            status: MusicServiceStatus,
        ): NotificationCompat.Builder {

            val base = builder
                .setContentTitle(title)
                .setContentText(content)
                .setSubText(subText)
                .setOngoing(status.isPlaying)
                .setLargeIcon(service.coverLoader.defaultCover)
                .clearActions()

            val actions =
                config.actions.map { processActions(it.notificationAction, status) }

            val positions =
                config.actions.mapIndexed { index, item ->
                    if (item.displayInCompat) index else -1
                }.filter { it > 0 }.toIntArray()

            return base
                .apply {
                    for (action in actions) addAction(action)
                }
                .setStyle(mediaStyle().setShowActionsInCompactView(*positions))
        }

        private fun processActions(action: NotificationAction?, status: MusicServiceStatus): Action {
            return if (action != null)
                Action(
                    Icons.notificationAction(action, status),
                    Texts.notificationAction(service.resources, action),
                    buildPlaybackPendingIntent(action.command)
                )
            else {
                Action(R.drawable.ic_notification, null, null)
            }
        }

        private fun prepareNotificationImages(
            notificationBuilder: NotificationCompat.Builder,
            bitmap: Bitmap?,
            paletteColor: Int,
        ): NotificationCompat.Builder {
            return if (bitmap != null) {
                notificationBuilder
                    .setLargeIcon(bitmap)
                    .also { builder ->
                        if (coloredNotification) {
                            if (paletteColor > 0) builder.color = paletteColor
                        }
                    }
            } else {
                notificationBuilder
            }
        }

        private fun emptyNotification(
            status: MusicServiceStatus,
            config: NotificationActionsConfig,
        ): NotificationCompat.Builder =
            prepareNotification(
                builder = notificationBuilder(service),
                title = service.getString(R.string.msg_empty),
                content = null,
                subText = null,
                config = config,
                status = status
            )

        override fun empty(status: MusicServiceStatus, config: NotificationActionsConfig) {
            postNotification(emptyNotification(status, config).build())
        }
    }

    /**
     * Classic Notification using [RemoteViews]
     */
    inner class ClassicNotification : Implementation {

        private var cachedSong: Song? = null
        private var cachedBitmap: Bitmap? = null
        private var cachedPaletteColor: Int = -1

        private fun common(
            notificationBuilder: NotificationCompat.Builder,
            title: String?,
            text1: String?,
            text2: String?,
            backgroundColor: Int,
            song: Song?,
            status: MusicServiceStatus,
            config: NotificationActionsConfig,
        ) {

            val layoutCompat: RemoteViews =
                buildRemoteViews(
                    R.layout.notification,
                    title, text1, text2, backgroundColor,
                    hasText2 = false, config
                )

            val layoutExpanded: RemoteViews =
                buildRemoteViews(
                    R.layout.notification_big,
                    title, text1, text2, backgroundColor,
                    hasText2 = true, config
                )

            val primaryTextColor = textColorOn(service, backgroundColor)
            val secondaryTextColor = secondaryTextColorOn(service, backgroundColor)

            layoutCompat.updateNotificationTextColor(primaryTextColor, secondaryTextColor, false)
            layoutExpanded.updateNotificationTextColor(primaryTextColor, secondaryTextColor, true)

            layoutCompat.updateNotificationAction(backgroundColor, status, config, true)
            layoutExpanded.updateNotificationAction(backgroundColor, status, config, false)

            notificationBuilder
                .setContent(layoutCompat)
                .setCustomBigContentView(layoutExpanded)
                .setOngoing(status.isPlaying)

            if (song != null && cachedSong == song) {

                val bitmap = cachedBitmap
                if (bitmap != null) {
                    layoutCompat.updateNotificationImages(bitmap, cachedPaletteColor, status, config, true)
                    layoutExpanded.updateNotificationImages(bitmap, cachedPaletteColor, status, config, false)
                }
            }

            postNotification(notificationBuilder.build())

            request?.dispose()
            if (song != null && cachedSong != song) {
                request = service.coverLoader.load(song) { bitmap: Bitmap?, color: Int ->
                    if (bitmap != null) {
                        layoutCompat.updateNotificationImages(bitmap, color, status, config, true)
                        layoutExpanded.updateNotificationImages(bitmap, color, status, config, false)
                        postNotification(notificationBuilder.build())

                        this.cachedSong = song
                        this.cachedBitmap = bitmap
                        this.cachedPaletteColor = color

                    }
                }
            }
        }

        override fun empty(status: MusicServiceStatus, config: NotificationActionsConfig) {
            common(
                notificationBuilder = notificationBuilder(service),
                title = service.getString(R.string.msg_empty), text1 = null, text2 = null,
                backgroundColor = Color.LTGRAY,
                song = null, status = status,
                config = config
            )
        }

        override fun update(song: Song, status: MusicServiceStatus, config: NotificationActionsConfig) {
            common(
                notificationBuilder = notificationBuilder(service),
                title = song.title, text1 = song.artistName, text2 = song.albumName,
                backgroundColor = Color.WHITE,
                song = song, status = status,
                config = config
            )
        }

        private fun buildRemoteViews(
            @LayoutRes layout: Int,
            title: String?,
            text1: String?,
            text2: String?,
            backgroundColor: Int,
            hasText2: Boolean,
            actionsConfig: NotificationActionsConfig,
        ): RemoteViews = RemoteViews(service.packageName, layout).apply {
            //region Text
            val hideTitle =
                if (hasText2) TextUtils.isEmpty(title) && TextUtils.isEmpty(text1) && TextUtils.isEmpty(text2)
                else TextUtils.isEmpty(title) && TextUtils.isEmpty(text1)

            if (hideTitle) {
                setViewVisibility(R.id.media_titles, View.INVISIBLE)
            } else {
                setViewVisibility(R.id.media_titles, View.VISIBLE)
                setTextViewText(R.id.title, title)
                setTextViewText(R.id.text, text1)
                if (hasText2) setTextViewText(R.id.text2, text2)
            }
            //endregion
            //region Default Artwork
            setImageViewResource(R.id.image, R.drawable.default_album_art)
            //endregion
            //region Color
            setBackgroundColor(backgroundColor)
            //endregion
            //region Actions
            setupActionButtons(actionsConfig)
            //endregion
        }

        private fun RemoteViews.setBackgroundColor(color: Int) =
            setInt(R.id.root, "setBackgroundColor", color)

        private fun RemoteViews.updateNotificationTextColor(
            primaryTextColor: Int,
            secondaryTextColor: Int,
            hasText2: Boolean,
        ) {
            setTextColor(R.id.title, primaryTextColor)
            setTextColor(R.id.text, secondaryTextColor)
            if (hasText2) {
                setTextColor(R.id.text2, secondaryTextColor)
            }
        }


        private fun RemoteViews.updateNotificationImages(
            bitmap: Bitmap,
            color: Int,
            status: MusicServiceStatus,
            config: NotificationActionsConfig,
            compatMode: Boolean,
        ) {
            setImageViewBitmap(R.id.image, bitmap)
            if (coloredNotification && color > 0) {
                setBackgroundColor(color)
                updateNotificationAction(color, status, config, compatMode)
            }
        }

        private val actionPlaceholders: List<Int> = listOf(
            R.id.action_placeholder1,
            R.id.action_placeholder2,
            R.id.action_placeholder3,
            R.id.action_placeholder4,
            R.id.action_placeholder5,
        )

        /**
         * Link intent with action buttons
         */
        private fun RemoteViews.setupActionButtons(config: NotificationActionsConfig) {
            val actions = config.actions.map { it.notificationAction }
            for (i in actionPlaceholders.indices) {
                val notificationAction = actions.getOrNull(i) ?: continue
                setOnClickPendingIntent(
                    actionPlaceholders[i],
                    buildPlaybackPendingIntent(notificationAction.command)
                )
            }
        }

        private fun RemoteViews.updateNotificationAction(
            backgroundColor: Int,
            status: MusicServiceStatus,
            config: NotificationActionsConfig,
            compatMode: Boolean,
        ) {
            val actions =
                if (compatMode)
                    config.actions.filter { it.displayInCompat }.map { it.notificationAction }
                else
                    config.actions.map { it.notificationAction }

            for (i in actionPlaceholders.indices) {
                val notificationAction = actions.getOrNull(i)
                if (notificationAction != null) {
                    setViewVisibility(actionPlaceholders[i], View.VISIBLE)
                    setImageViewBitmap(
                        actionPlaceholders[i],
                        icon(notificationAction, status, backgroundColor)
                    )
                } else {
                    // hide
                    setViewVisibility(actionPlaceholders[i], View.GONE)
                }
            }

        }

        /**
         * @return Icon Bitmap of this [action]
         */
        private fun icon(action: NotificationAction, status: MusicServiceStatus, backgroundColor: Int): Bitmap {
            val color = textColorOn(service, backgroundColor)
            val drawable = service.getTintedDrawable(Icons.notificationAction(action, status), color)!!
            return drawable.toBitmap(
                width = (drawable.intrinsicWidth * 1.5f).toInt(),
                height = (drawable.intrinsicHeight * 1.5f).toInt()
            )
        }

    }
    //endregion

    //region Misc Util
    /**
     * PendingIntent for Playback control buttons
     * @param action actions in [MusicService]
     * @return PendingIntent to operation action
     */
    private fun buildPlaybackPendingIntent(action: String): PendingIntent =
        PendingIntent.getService(
            service,
            0,
            Intent(action).apply { component = ComponentName(service, MusicService::class.java) },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    /**
     * PendingIntent to bring the application to foreground
     */
    private val clickPendingIntent: PendingIntent
        get() = PendingIntent.getActivity(
            service,
            0,
            NotificationSplashActivity.launchingIntent(
                service, Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
            ),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    /**
     * PendingIntent to quit/stop
     */
    private val deletePendingIntent: PendingIntent
        get() = buildPlaybackPendingIntent(ACTION_QUIT_BY_NOTIFICATION)
    //endregion

    companion object {
        private const val NOTIFICATION_CHANNEL_ID = "playing_notification"
        private const val NOTIFICATION_ID = 1
        private const val NOTIFICATION_UPDATE_DEBOUNCE_MS = 250L

        const val VERSION_SET_COVER_USING_METADATA = Build.VERSION_CODES.R
    }
}
