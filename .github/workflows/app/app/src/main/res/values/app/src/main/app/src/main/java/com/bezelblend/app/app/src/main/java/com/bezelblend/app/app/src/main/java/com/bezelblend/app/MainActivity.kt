package com.bezelblend.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private var widthVal = 90f
    private var radiusVal = 48f
    private var alphaVal = 230

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 80, 64, 64)
        }

        val title = TextView(this).apply {
            text = "베젤 블렌드 (Bezel Blend)"
            textSize = 24f
            setPadding(0, 0, 0, 48)
        }
        layout.addView(title)

        val toggleBtn = Button(this).apply {
            text = "오버레이 켜기 (권한 허용 필요)"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    startOverlay()
                }
            }
        }
        layout.addView(toggleBtn)

        val stopBtn = Button(this).apply {
            text = "오버레이 끄기"
            setOnClickListener {
                stopService(Intent(this@MainActivity, BezelOverlayService::class.java))
            }
        }
        layout.addView(stopBtn)

        layout.addView(createSlider("그라데이션 두께 (폭)", 200, widthVal.toInt()) {
            widthVal = it.toFloat()
            updateOverlay()
        })

        layout.addView(createSlider("모서리 둥글기 (곡률)", 120, radiusVal.toInt()) {
            radiusVal = it.toFloat()
            updateOverlay()
        })

        layout.addView(createSlider("투명도 (어두움 강도)", 255, alphaVal) {
            alphaVal = it
            updateOverlay()
        })

        setContentView(layout)
    }

    private fun createSlider(label: String, max: Int, initial: Int, onChange: (Int) -> Unit): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 36, 0, 0)
        }
        val tv = TextView(this).apply { text = "$label: $initial" }
        val seekBar = SeekBar(this).apply {
            this.max = max
            progress = initial
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    tv.text = "$label: $p"
                    onChange(p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        box.addView(tv)
        box.addView(seekBar)
        return box
    }

    private fun startOverlay() {
        val intent = Intent(this, BezelOverlayService::class.java)
        startForegroundService(intent)
        updateOverlay()
    }

    private fun updateOverlay() {
        val intent = Intent(this, BezelOverlayService::class.java).apply {
            action = BezelOverlayService.ACTION_UPDATE
            putExtra(BezelOverlayService.EXTRA_WIDTH, widthVal)
            putExtra(BezelOverlayService.EXTRA_RADIUS, radiusVal)
            putExtra(BezelOverlayService.EXTRA_ALPHA, alphaVal)
        }
        startService(intent)
    }
}
