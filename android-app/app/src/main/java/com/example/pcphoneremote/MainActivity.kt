
package com.example.pcphoneremote

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var ipInput: EditText
    private lateinit var tokenInput: EditText

    private val projectionRequest = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        val title = TextView(this).apply {
            text = "PC Phone Remote\n\nConnect your phone to the same Wi-Fi as your PC."
            textSize = 19f
        }

        layout.addView(title)

        ipInput = EditText(this).apply {
            hint = "PC IP Address (192.168.1.10)"
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        tokenInput = EditText(this).apply {
            hint = "Pairing Token"
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        layout.addView(ipInput)
        layout.addView(tokenInput)

        val accessibilityButton = Button(this).apply {
            text = "Enable Accessibility Control"

            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        }

        layout.addView(accessibilityButton)

        val connectButton = Button(this).apply {
            text = "Connect & Start Mirroring"

            setOnClickListener {

                val host = ipInput.text.toString().trim()
                val token = tokenInput.text.toString().trim()

                if (host.isEmpty()) {
                    ipInput.error = "Enter PC IP address"
                    return@setOnClickListener
                }

                if (token.isEmpty()) {
                    tokenInput.error = "Enter pairing token"
                    return@setOnClickListener
                }

                RemoteConfig.host = host
                RemoteConfig.token = token

                val manager =
                    getSystemService(MEDIA_PROJECTION_SERVICE)
                            as MediaProjectionManager

                val captureIntent =
                    manager.createScreenCaptureIntent()

                startActivityForResult(
                    captureIntent,
                    projectionRequest
                )
            }
        }

        layout.addView(connectButton)

        layout.addView(TextView(this).apply {
            text = """
                
                Instructions:
                
                1. Connect PC and phone to same Wi-Fi.
                2. Enter PC IP address.
                3. Enter pairing token.
                4. Enable Accessibility service.
                5. Approve screen sharing permission.
                
                Keep this app running while sharing.
            """.trimIndent()

            textSize = 14f
            setPadding(0, 25, 0, 0)
        })

        setContentView(layout)
    }

    @Deprecated("Deprecated Android API retained for compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (
            requestCode == projectionRequest &&
            resultCode == Activity.RESULT_OK &&
            data != null
        ) {

            val serviceIntent = Intent(
                this@MainActivity,
                ProjectionService::class.java
            ).apply {

                putExtra("resultCode", resultCode)
                putExtra("data", data)

            }

            // Start Android Foreground Service
            this@MainActivity.startForegroundService(
                serviceIntent
            )
        }
    }
}
