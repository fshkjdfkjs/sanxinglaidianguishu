package com.custom.callerlocation

import android.app.role.RoleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        Toast.makeText(this, "来电识别服务状态已更新", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 120, 64, 64)
        }

        val title = TextView(this).apply {
            text = "台版三星 · 离线来电归属地"
            textSize = 22f
            setPadding(0, 0, 0, 40)
        }

        val overlayBtn = Button(this).apply {
            text = "1. 开启悬浮窗权限（显示在其他应用上）"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } else {
                    Toast.makeText(this@MainActivity, "悬浮窗权限已开启", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val roleBtn = Button(this).apply {
            text = "2. 设为系统来电识别服务（免后台保活）"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val rm = getSystemService(RoleManager::class.java)
                    if (rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                        roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                    }
                }
            }
        }

        val posLabel = TextView(this).apply {
            text = "悬浮窗垂直高度（预览时也可直接用手指拖动）：${LocationScreeningService.getSavedY(this@MainActivity)}"
            textSize = 14f
            setPadding(0, 48, 0, 16)
        }

        val seekBar = SeekBar(this).apply {
            max = 1800
            progress = LocationScreeningService.getSavedY(this@MainActivity)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    val safeY = value.coerceAtLeast(80)
                    posLabel.text = "悬浮窗垂直高度（预览时也可直接用手指拖动）：$safeY"
                    if (fromUser) {
                        LocationScreeningService.saveY(this@MainActivity, safeY)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val testBtn = Button(this).apply {
            text = "3. 弹出悬浮窗预览（可按住上下拖动）"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "请先完成第 1 步开启悬浮窗权限", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                PhoneDataLookup.init(applicationContext)
                val sample = "193 5556 4859"
                val result = PhoneDataLookup.query(sample)
                LocationScreeningService.showOverlay(applicationContext, sample, result)
            }
        }

        layout.addView(title)
        layout.addView(overlayBtn)
        layout.addView(roleBtn)
        layout.addView(posLabel)
        layout.addView(seekBar)
        layout.addView(testBtn)
        setContentView(layout)
    }
}
