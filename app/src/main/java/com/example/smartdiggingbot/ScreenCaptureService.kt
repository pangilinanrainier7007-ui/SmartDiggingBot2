
package com.example.smartdiggingbot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager

class ScreenCaptureService : Service() {

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private val channelId = "smart_digging_capture"
    private val handler = Handler(Looper.getMainLooper())

    private var lastAnalysisTime = 0L
    private var frameCount = 0L

    private val regionalAnalyzer = RegionalMotionAnalyzer()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                1001,
                createNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(1001, createNotification())
        }

        val resultCode = intent?.getIntExtra("resultCode", 0) ?: 0

        val permissionData: Intent? =
            if (Build.VERSION.SDK_INT >= 33) {
                intent?.getParcelableExtra(
                    "permissionData",
                    Intent::class.java
                )
            } else {
                @Suppress("DEPRECATION")
                intent?.getParcelableExtra("permissionData")
            }

        if (permissionData == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val manager = getSystemService(
            Context.MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        projection = manager.getMediaProjection(
            resultCode,
            permissionData
        )

        if (projection == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        startCapture()
        return START_NOT_STICKY
    }

    private fun startCapture() {

        val metrics = DisplayMetrics()

        val windowManager =
            getSystemService(Context.WINDOW_SERVICE) as WindowManager

        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)

        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        imageReader = ImageReader.newInstance(
            width,
            height,
            PixelFormat.RGBA_8888,
            2
        )

        imageReader?.setOnImageAvailableListener(
            { reader ->
                val image = reader.acquireLatestImage()

                if (image != null) {
                    try {
                        analyzeFrame(image)
                    } catch (e: Exception) {
                        Log.e(
                            "SmartDiggingBot",
                            "Frame analysis error",
                            e
                        )
                    } finally {
                        image.close()
                    }
                }
            },
            handler
        )

        projection?.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() {
                    releaseCapture(false)
                    stopSelf()
                }
            },
            handler
        )

        virtualDisplay = projection?.createVirtualDisplay(
            "SmartDiggingBotCapture",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null,
            handler
        )
    }

    private fun analyzeFrame(image: Image) {

        frameCount++

        val now = SystemClock.elapsedRealtime()

        if (now - lastAnalysisTime < 1000L) {
            return
        }

        lastAnalysisTime = now

        val plane = image.planes[0]
        val buffer = plane.buffer

        val width = image.width
        val height = image.height
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride

        var totalBrightness = 0L
        var samples = 0

        val regions = Array(4) {
            mutableListOf<Int>()
        }

        val stepX = maxOf(1, width / 40)
        val stepY = maxOf(1, height / 40)

        for (y in 0 until height step stepY) {
            for (x in 0 until width step stepX) {

                val index =
                    y * rowStride + x * pixelStride

                if (index + 2 >= buffer.limit()) {
                    continue
                }

                val red =
                    buffer.get(index).toInt() and 0xFF

                val green =
                    buffer.get(index + 1).toInt() and 0xFF

                val blue =
                    buffer.get(index + 2).toInt() and 0xFF

                val brightness =
                    (red * 299L +
                     green * 587L +
                     blue * 114L) / 1000L

                totalBrightness += brightness
                samples++

                val isRight = x >= width / 2
                val isBottom = y >= height / 2

                val regionIndex = when {
                    !isRight && !isBottom -> 0
                    isRight && !isBottom -> 1
                    !isRight && isBottom -> 2
                    else -> 3
                }

                regions[regionIndex].add(
                    brightness.toInt()
                )
            }
        }

        val movement = regionalAnalyzer.analyze(
            regions.map { it.toIntArray() }
        )

        val averageBrightness =
            if (samples > 0) {
                totalBrightness / samples
            } else {
                0L
            }

        Log.d(
            "SmartDiggingBot",
            "Frame $frameCount | " +
            "Brightness: $averageBrightness | " +
            "Top-left: ${movement[0]}% | " +
            "Top-right: ${movement[1]}% | " +
            "Bottom-left: ${movement[2]}% | " +
            "Bottom-right: ${movement[3]}%"
        )

        updateProcessingNotification(
            frameCount,
            width,
            height,
            averageBrightness,
            movement
        )
    }

    private fun updateProcessingNotification(
        frames: Long,
        width: Int,
        height: Int,
        brightness: Long,
        movement: IntArray
    ) {

        val notification = Notification.Builder(
            this,
            channelId
        )
            .setContentTitle("Smart Digging Bot")
            .setContentText("Regional movement detection active")
            .setStyle(
                Notification.BigTextStyle().bigText(
                    "Processing active\n" +
                    "Frames analyzed: $frames\n" +
                    "Resolution: ${width}x${height}\n" +
                    "Average brightness: $brightness\n\n" +
                    "TOP LEFT: ${movement[0]}%\n" +
                    "TOP RIGHT: ${movement[1]}%\n" +
                    "BOTTOM LEFT: ${movement[2]}%\n" +
                    "BOTTOM RIGHT: ${movement[3]}%"
                )
            )
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()

        val manager = getSystemService(
            NotificationManager::class.java
        )

        manager.notify(1001, notification)
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= 26) {

            val channel = NotificationChannel(
                channelId,
                "Smart Digging Screen Capture",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(
                NotificationManager::class.java
            ).createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {

        return Notification.Builder(this, channelId)
            .setContentTitle("Smart Digging Bot")
            .setContentText("Screen capture is active")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
    }

    private fun releaseCapture(stopProjection: Boolean) {

        val oldProjection = projection
        projection = null

        virtualDisplay?.release()
        virtualDisplay = null

        imageReader?.setOnImageAvailableListener(null, null)
        imageReader?.close()
        imageReader = null

        if (stopProjection) {
            oldProjection?.stop()
        }
    }

    override fun onDestroy() {
        releaseCapture(true)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

private class RegionalMotionAnalyzer {

    private var previousRegions: List<IntArray>? = null

    fun analyze(
        currentRegions: List<IntArray>,
        threshold: Int = 25
    ): IntArray {

        val previous = previousRegions

        if (
            previous == null ||
            previous.size != currentRegions.size
        ) {
            previousRegions = currentRegions.map {
                it.copyOf()
            }

            return IntArray(4) { 0 }
        }

        val results = IntArray(4)

        for (region in 0 until 4) {

            val current = currentRegions[region]
            val old = previous[region]

            if (current.size != old.size || current.isEmpty()) {
                results[region] = 0
                continue
            }

            var changedCells = 0

            for (i in current.indices) {

                val difference = kotlin.math.abs(
                    current[i] - old[i]
                )

                if (difference >= threshold) {
                    changedCells++
                }
            }

            results[region] =
                (changedCells * 100) / current.size
        }

        previousRegions = currentRegions.map {
            it.copyOf()
        }

        return results
    }

    fun reset() {
        previousRegions = null
    }
}
