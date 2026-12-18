
package com.example.smartdiggingbot

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 40, 36, 24)
        }

        val title = TextView(this).apply {
            text = "SMART DIGGING BOT"
            textSize = 24f
        }

        layout.addView(title)

        val description = TextView(this).apply {
            text = """
                Realme Android Edition

                Planned features:

                1. Smart hole detection
                2. Character tracking
                3. Zoom-adaptive detection
                4. Different-colored crab detection
                5. Sword selection and crab attacks
                6. No-shovel emergency pause
                7. Automatic tracking recovery

                Current version: Prototype
            """.trimIndent()
            textSize = 16f
            setPadding(0, 24, 0, 24)
        }

        layout.addView(description)

        val accessibilityButton = Button(this).apply {
            text = "Accessibility Settings"
            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        }

        layout.addView(accessibilityButton)

        setContentView(layout)
    }
}
