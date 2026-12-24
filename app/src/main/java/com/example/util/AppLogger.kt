package com.example.util

import android.util.Log
import com.example.BuildConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Debug-gated logger that strips Logcat `d`/`v`/`i` output in release builds while retaining
 * a lightweight in-memory ring buffer so the in-app Stream Debug panel stays useful in all builds.
 */
object AppLogger {
    private const val MAX_RING_ENTRIES = 160
    private val ringBuffer = ArrayDeque<String>(MAX_RING_ENTRIES)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    private fun record(level: String, tag: String, message: String) {
        val line = synchronized(timeFormat) {
            "${timeFormat.format(Date())} [$level/$tag] $message"
        }
        synchronized(ringBuffer) {
            if (ringBuffer.size >= MAX_RING_ENTRIES) {
                ringBuffer.removeFirst()
            }
            ringBuffer.addLast(line)
        }
    }

    fun recentLogs(limit: Int = 60): List<String> {
        return synchronized(ringBuffer) {
            ringBuffer.toList().takeLast(limit)
        }
    }

    fun d(tag: String, message: String) {
        record("D", tag, message)
        if (BuildConfig.DEBUG) Log.d(tag, message)
    }

    fun v(tag: String, message: String) {
        record("V", tag, message)
        if (BuildConfig.DEBUG) Log.v(tag, message)
    }

    fun i(tag: String, message: String) {
        record("I", tag, message)
        if (BuildConfig.DEBUG) Log.i(tag, message)
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        record("W", tag, if (throwable != null) "$message (${throwable.message})" else message)
        if (BuildConfig.DEBUG) {
            if (throwable != null) Log.w(tag, message, throwable) else Log.w(tag, message)
        }
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        record("E", tag, if (throwable != null) "$message (${throwable.message})" else message)
        if (BuildConfig.DEBUG) {
            if (throwable != null) Log.e(tag, message, throwable) else Log.e(tag, message)
        }
    }
}
