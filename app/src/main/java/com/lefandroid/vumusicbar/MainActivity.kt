package com.lefandroid.vumusicbar

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scrollView = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(56, 64, 56, 64)
        }

        val title = TextView(this).apply {
            text = "VUMusicBar"
            textSize = 26f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 16)
        }

        val subtitle = TextView(this).apply {
            text = "20-bands Live Audio Spectrum Widget"
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 40)
        }

        val startBtn = Button(this).apply {
            text = "1. Rechten geven & Service starten"
            setOnClickListener { checkPermissionsAndStart() }
        }

        val stopBtn = Button(this).apply {
            text = "Service stoppen"
            setOnClickListener {
                stopService(Intent(this@MainActivity, VuOverlayService::class.java))
                Toast.makeText(this@MainActivity, "VUMusicBar gestopt", Toast.LENGTH_SHORT).show()
            }
        }

        val guide = TextView(this).apply {
            text = """
                
                GEBRUIKSAANWIJZING:
                
                1. Tik hierboven op 'Rechten geven & Service starten' en sta audio-uitlezing en meldingen toe.
                
                2. Ga naar je startscherm, houd een lege plek ingedrukt en kies 'Widgets'.
                
                3. Zoek 'VUMusicBar' en sleep de widget naar de gewenste plek (bijv. onder je muziekspeler).
                
                4. Houd de widget even ingedrukt om de breedte en hoogte op maat te schalen.
                
                5. Start je muziek (zoals VLC of Spotify): de 20 balkjes tonen live het spectrum van bas (links) tot hoge tonen (rechts) in groen, blauw en rood.
                
                Licentie: GNU GPL v3.0
            """.trimIndent()
            textSize = 14f
            setPadding(0, 48, 0, 0)
        }

        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(startBtn)
        layout.addView(stopBtn)
        layout.addView(guide)
        scrollView.addView(layout)

        setContentView(scrollView)
    }

    private fun checkPermissionsAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 102)
            return
        }

        val serviceIntent = Intent(this, VuOverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        Toast.makeText(this, "VUMusicBar service actief!", Toast.LENGTH_SHORT).show()
    }
}
