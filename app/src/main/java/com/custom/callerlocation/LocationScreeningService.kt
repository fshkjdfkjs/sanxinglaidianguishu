package com.custom.callerlocation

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
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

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
        fun showOverlay(context: Context, number: String, info: String) {
            if (!Settings.canDrawOverlays(context)) return
            val wm = context.getSystemService(WINDOW_SERVICE) as WindowManager

            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#EB1C1C1E"))
                cornerRadius = 64f
                setStroke(2, Color.parseColor("#33FFFFFF"))
            }

            val container = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = bg
                setPadding(56, 26, 56, 26)
                gravity = Gravity.CENTER
                elevation = 16f
            }

            val locationText = TextView(context).apply {
                text = info
                setTextColor(Color.WHITE)
                textSize = 17f
                paint.isFakeBoldText = true
                gravity = Gravity.CENTER
            }

            val numberText = TextView(context).apply {
                text = number
                setTextColor(Color.parseColor("#B3FFFFFF"))
                textSize = 13f
                gravity = Gravity.CENTER
            }

            container.addView(locationText)
            container.addView(numberText)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = 210
            }

            wm.addView(container, params)
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching { wm.removeView(container) }
            }, 15_000)
        }
    }
}
