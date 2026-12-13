package com.custom.callerlocation

import android.app.role.RoleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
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
            setPadding(64, 140, 64, 64)
        }

        val title = TextView(this).apply {
            text = "台版三星 · 离线来电归属地"
            textSize = 22f
            setPadding(0, 0, 0, 48)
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

        val testBtn = Button(this).apply {
            text = "3. 点击预览悬浮窗效果"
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
        layout.addView(testBtn)
        setContentView(layout)
    }
}
