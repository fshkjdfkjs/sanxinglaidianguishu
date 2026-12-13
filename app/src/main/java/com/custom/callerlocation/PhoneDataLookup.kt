package com.custom.callerlocation

import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder

object PhoneDataLookup {
    private var dataBytes: ByteArray? = null

    private val areaCodes = mapOf(
        "010" to "北京", "020" to "广东 广州", "021" to "上海", "022" to "天津",
        "023" to "重庆", "024" to "辽宁 沈阳", "025" to "江苏 南京", "027" to "湖北 武汉",
        "028" to "四川 成都", "029" to "陕西 西安", "0551" to "安徽 合肥", "0571" to "浙江 杭州",
        "0755" to "广东 深圳", "0512" to "江苏 苏州", "0532" to "山东 青岛", "0592" to "福建 厦门"
    )

    fun init(context: Context) {
        if (dataBytes == null) {
            dataBytes = context.assets.open("phone.dat").use { it.readBytes() }
        }
    }

    fun query(rawNumber: String): String {
        val clean = rawNumber.replace(Regex("[^0-9]"), "").removePrefix("86")

        if (clean.startsWith("0")) {
            val prefix3 = clean.take(3)
            val prefix4 = clean.take(4)
            areaCodes[prefix3]?.let { return "$it · 固话" }
            areaCodes[prefix4]?.let { return "$it · 固话" }
            return "未知固话区号"
        }

        if (clean.length < 7) return "本地 / 短号"
        val prefix = clean.substring(0, 7).toIntOrNull() ?: return "未知号码"
        val bytes = dataBytes ?: return "号段库未加载"

        val headerBuf = ByteBuffer.wrap(bytes, 0, 8).order(ByteOrder.LITTLE_ENDIAN)
        headerBuf.int
        val firstIndexOffset = headerBuf.int
        val indexCount = (bytes.size - firstIndexOffset) / 9

        var left = 0
        var right = indexCount - 1
        while (left <= right) {
            val mid = (left + right) ushr 1
            val base = firstIndexOffset + mid * 9
            val curPrefix = ByteBuffer.wrap(bytes, base, 4).order(ByteOrder.LITTLE_ENDIAN).int
            when {
                curPrefix < prefix -> left = mid + 1
                curPrefix > prefix -> right = mid - 1
                else -> {
                    val recordOffset = ByteBuffer.wrap(bytes, base + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
                    val carrierCode = bytes[base + 8].toInt()
                    var end = recordOffset
                    while (end < bytes.size && bytes[end] != 0.toByte()) end++
                    val parts = String(bytes, recordOffset, end - recordOffset, Charsets.UTF_8).split("|")
                    val province = parts.getOrElse(0) { "" }
                    val city = parts.getOrElse(1) { "" }
                    val location = if (province == city) province else "$province $city"
                    val carrier = when (carrierCode) {
                        1 -> "移动"
                        2 -> "联通"
                        3 -> "电信"
                        4 -> "电信虚拟"
                        5 -> "联通虚拟"
                        6 -> "移动虚拟"
                        7, 8 -> "广电"
                        else -> ""
                    }
                    return if (carrier.isNotEmpty()) "$location · $carrier" else location
                }
            }
        }
        return "未知归属地"
    }
}
