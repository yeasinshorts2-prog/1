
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
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {

    private lateinit var ipInput: EditText
    private lateinit var tokenInput: EditText

    private val projectionRequest = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        fun field(hintText: String): EditText {
            return EditText(this).apply {
                hint = hintText
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
        }

        layout.addView(TextView(this).apply {
            text = "PC Phone Remote\nConnect your Android phone to the same Wi-Fi as your Windows PC."
            textSize = 19f
        })

        ipInput = field("PC IP address (example: 192.168.1.10)")
        tokenInput = field("Pairing token")

        layout.addView(ipInput)
        layout.addView(tokenInput)

        layout.addView(Button(this).apply {
            text = "Enable Accessibility Control"

            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        })

        layout.addView(Button(this).apply {
            text = "Connect & Start Mirroring"

            setOnClickListener {

                val host = ipInput.text.toString().trim()
                val token = tokenInput.text.toString().trim()

                if (host.isBlank() || token.isBlank()) {
                    ipInput.error = "Enter PC IP"
                    tokenInput.error = "Enter pairing token"
                    return@setOnClickListener
                }

                RemoteConfig.host = host
                RemoteConfig.token = token

                val manager =
                    getSystemService(MEDIA_PROJECTION_SERVICE)
                            as MediaProjectionManager

                startActivityForResult(
                    manager.createScreenCaptureIntent(),
                    projectionRequest
                )
            }
        })

        layout.addView(TextView(this).apply {
            text = "Approve screen capture and enable Accessibility service to control your phone."
            textSize = 13f
            setPadding(0, 24, 0, 0)
        })

        setContentView(layout)
    }

    @Deprecated("Deprecated API retained for compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (
            requestCode == projectionRequest &&
            resultCode == Activity.RESULT_OK &&
            data != null
        ) {
            val serviceIntent = Intent(
                this,
                ProjectionService::class.java
            ).apply {
                putExtra("resultCode", resultCode)
                putExtra("data", data)
            }

            // Correct Foreground Service launch
            ContextCompat.startForegroundService(
                this,
                serviceIntent
            )
        }
    }
}
