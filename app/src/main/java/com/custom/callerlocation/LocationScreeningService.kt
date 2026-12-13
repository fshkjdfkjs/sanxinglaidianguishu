package com.custom.callerlocation

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telecom.Call
import android.telecom.CallScreeningService
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

class LocationScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        respondToCall(callDetails, CallResponse.Builder().build())

        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) return
        val number = callDetails.handle?.schemeSpecificPart ?: return

        PhoneDataLookup.init(applicationContext)
        val info = PhoneDataLookup.query(number)

        Handler(Looper.getMainLooper()).post {
            showOverlay(applicationContext, number, info)
        }
    }

    companion object {
        private const val PREFS_NAME = "overlay_prefs"
        private const val KEY_Y = "overlay_y"
        const val DEFAULT_Y = 580

        fun getSavedY(context: Context): Int {
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_Y, DEFAULT_Y)
        }

        fun saveY(context: Context, y: Int) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_Y, y)
                .apply()
        }

        @SuppressLint("ClickableViewAccessibility")
        fun showOverlay(context: Context, number: String, info: String) {
            if (!Settings.canDrawOverlays(context)) return
            val wm = context.getSystemService(WINDOW_SERVICE) as WindowManager

            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#E61C1C1E"))
                cornerRadius = 48f
                setStroke(2, Color.parseColor("#40FFFFFF"))
            }

            val container = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                background = bg
                setPadding(44, 20, 44, 20)
                gravity = Gravity.CENTER_VERTICAL
                elevation = 16f
            }

            val locationText = TextView(context).apply {
                text = "📍 $info"
                setTextColor(Color.WHITE)
                textSize = 15f
                paint.isFakeBoldText = true
            }

            container.addView(locationText)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = getSavedY(context)
            }

            // 支持手指上下拖动位置并自动保存，轻点可提前关闭
            var initialY = 0
            var initialTouchY = 0f
            container.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialY = params.y
                        initialTouchY = event.rawY
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val deltaY = (event.rawY - initialTouchY).toInt()
                        params.y = (initialY + deltaY).coerceAtLeast(60)
                        runCatching { wm.updateViewLayout(container, params) }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (abs(event.rawY - initialTouchY) < 12) {
                            runCatching { wm.removeView(container) }
                        } else {
                            saveY(context, params.y)
                        }
                        true
                    }
                    else -> false
                }
            }

            wm.addView(container, params)
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching { wm.removeView(container) }
            }, 15_000)
        }
    }
}

