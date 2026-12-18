package com.example.smartdiggingbot

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var projectionManager: MediaProjectionManager
    private lateinit var statusText: TextView

    companion object {
        private const val SCREEN_CAPTURE_REQUEST = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        projectionManager = getSystemService(
            Context.MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 40, 36, 24)
        }

        val title = TextView(this).apply {
            text = "SMART DIGGING BOT"
            textSize = 25f
        }

        layout.addView(title)

        val description = TextView(this).apply {
            text = """
                Realme Android Edition

                Screen Capture Prototype

                Next features:
                - Character tracking
                - Hole detection
                - Crab recognition
                - No-shovel emergency stop
            """.trimIndent()
            textSize = 16f
            setPadding(0, 24, 0, 24)
        }

        layout.addView(description)

        statusText = TextView(this).apply {
            text = "Status: Stopped"
            textSize = 16f
            setPadding(0, 20, 0, 20)
        }

        layout.addView(statusText)

        val startButton = Button(this).apply {
            text = "START SCREEN CAPTURE"
            setOnClickListener {
                val captureIntent =
                    projectionManager.createScreenCaptureIntent()

                startActivityForResult(
                    captureIntent,
                    SCREEN_CAPTURE_REQUEST
                )
            }
        }

        layout.addView(startButton)

        val stopButton = Button(this).apply {
            text = "STOP SCREEN CAPTURE"
            setOnClickListener {
                stopService(
                    Intent(
                        this@MainActivity,
                        ScreenCaptureService::class.java
                    )
                )

                statusText.text = "Status: Stopped"
            }
        }

        layout.addView(stopButton)

        setContentView(layout)
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == SCREEN_CAPTURE_REQUEST) {

            if (resultCode == RESULT_OK && data != null) {

                val serviceIntent = Intent(
                    this,
                    ScreenCaptureService::class.java
                ).apply {
                    putExtra("resultCode", resultCode)
                    putExtra("permissionData", data)
                }

                startForegroundService(serviceIntent)

                statusText.text =
                    "Status: Screen capture permission granted"

            } else {
                statusText.text =
                    "Status: Screen capture permission denied"
            }
        }
    }
}
