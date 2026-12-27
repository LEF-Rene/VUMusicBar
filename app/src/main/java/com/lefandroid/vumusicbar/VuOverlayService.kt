package com.lefandroid.vumusicbar

import android.app.*
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.media.audiofx.Visualizer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import android.content.Context
import android.media.AudioManager

class VuOverlayService : Service() {

    private lateinit var vuView: VuSpectrumView
    private var visualizer: Visualizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isRunning = false

    private var reusableBitmap: android.graphics.Bitmap? = null

    private val updateRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (!audioManager.isMusicActive) {
                vuView.updateFft(ByteArray(32))
            }
            pushFrameToWidgets()
            handler.postDelayed(this, 20L) // ~50 fps voor directere respons zonder lag
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        vuView = VuSpectrumView(this)
        startForegroundServiceNotification()
        setupVisualizer()
        isRunning = true
        handler.post(updateRunnable)
    }

    private fun startForegroundServiceNotification() {
        val channelId = "vu_music_bar_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "VUMusicBar Widget Service",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("VUMusicBar Widget actief")
            .setContentText("Audio-spectrum wordt weergegeven op je startscherm")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()

        startForeground(1, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (visualizer == null) {
            setupVisualizer()
        }
        return START_STICKY
    }

    private fun pushFrameToWidgets() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val componentName = ComponentName(this, VuWidgetProvider::class.java)
        val widgetIds = appWidgetManager.getAppWidgetIds(componentName)

        if (widgetIds.isEmpty()) return

        val density = resources.displayMetrics.density

        for (widgetId in widgetIds) {
            val options = appWidgetManager.getAppWidgetOptions(widgetId)
            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 300)
            val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 100)
            val widthPx = (minW * density).toInt().coerceIn(150, 1200)
            val heightPx = (minH * density).toInt().coerceIn(50, 600)

            val bitmap = vuView.renderToBitmap(widthPx, heightPx)
            val views = RemoteViews(packageName, R.layout.vu_widget)
            views.setImageViewBitmap(R.id.vu_widget_image, bitmap)

            appWidgetManager.partiallyUpdateAppWidget(widgetId, views)
        }
    }

    private fun setupVisualizer() {
        try {
            visualizer?.enabled = false
            visualizer?.release()

            visualizer = Visualizer(0).apply {
                captureSize = Visualizer.getCaptureSizeRange()[1]
                // AS_PLAYED zorgt dat zachte muziek (pianissimo) ook echt zacht blijft!
                scalingMode = Visualizer.SCALING_MODE_NORMALIZED
                setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, rate: Int) {
                        if (waveform != null) {
                            vuView.updateWaveform(waveform)
                        }
                    }
                    override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, rate: Int) {
                        if (fft != null) {
                            vuView.updateFft(fft)
                        }
                    }
                },Visualizer.getMaxCaptureRate(), true, true)

                enabled = true
            }
        } catch (e: Exception) {
            e.printStackTrace()
            handler.postDelayed({ setupVisualizer() }, 2000)
        }
    }

    override fun onDestroy() {
        isRunning = false
        handler.removeCallbacksAndMessages(null)
        visualizer?.enabled = false
        visualizer?.release()
        super.onDestroy()
    }
}
