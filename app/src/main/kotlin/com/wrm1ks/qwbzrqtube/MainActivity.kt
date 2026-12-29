package com.wrm1ks.qwbzrqtube

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var results: LinearLayout
    private lateinit var runButton: Button
    private lateinit var summary: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(18, 18, 18)
        window.navigationBarColor = Color.rgb(18, 18, 18)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(18, 18, 18))
            setPadding(dp(20), dp(24), dp(20), dp(20))
        }
        root.addView(TextView(this).apply {
            text = "QwbzrqTube"
            textSize = 28f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = "Проверка соединения • МегаФон • 0.2"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(5), 0, dp(18))
        })
        summary = TextView(this).apply {
            text = "Нажми «Проверить сеть», чтобы проверить доступность сервисов YouTube."
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(Color.rgb(38, 38, 38))
        }
        root.addView(summary, LinearLayout.LayoutParams(-1, -2))
        runButton = Button(this).apply {
            text = "Проверить сеть"
            isAllCaps = false
            setOnClickListener { runChecks() }
        }
        root.addView(runButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })

        val scroll = ScrollView(this)
        results = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, dp(12))
        }
        scroll.addView(results)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "Диагностика не меняет настройки сети и не использует VPN или прокси."
            textSize = 12f
            setTextColor(Color.GRAY)
            setPadding(0, dp(8), 0, 0)
        })
        setContentView(root)
    }

    private fun runChecks() {
        runButton.isEnabled = false
        runButton.text = "Проверяем…"
        summary.text = "Идёт проверка DNS и HTTPS-доступности."
        results.removeAllViews()
        executor.execute {
            val checks = listOf(
                Check("Основной сайт YouTube", "www.youtube.com"),
                Check("Домен видеосерверов", "googlevideo.com"),
                Check("Миниатюры", "i.ytimg.com"),
                Check("Контрольный сайт (Google)", "www.google.com")
            )
            val report = checks.map { checkHost(it) }
            runOnUiThread {
                report.forEach { addResult(it) }
                val passed = report.count { it.reachable }
                summary.text = "Доступно: $passed из ${report.size}\nПроверено: " +
                    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                runButton.isEnabled = true
                runButton.text = "Проверить ещё раз"
            }
        }
    }

    private fun checkHost(check: Check): Result {
        val started = System.currentTimeMillis()
        return try {
            val addresses = InetAddress.getAllByName(check.host)
            val dnsMs = System.currentTimeMillis() - started
            val endpoint = when (check.host) {
                "www.youtube.com" -> "https://www.youtube.com/generate_204"
                "i.ytimg.com" -> "https://i.ytimg.com/"
                "www.google.com" -> "https://www.google.com/generate_204"
                "googlevideo.com" -> "https://googlevideo.com/"
                else -> "https://www.google.com/"
            }
            val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 7000
                readTimeout = 7000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "QwbzrqTube-Network-Test/0.1")
            }
            val code = try { connection.responseCode } finally { connection.disconnect() }
            Result(check.title, check.host, true, addresses.size, dnsMs, code, null)
        } catch (e: Exception) {
            Result(check.title, check.host, false, 0, System.currentTimeMillis() - started, null,
                e.localizedMessage ?: e.javaClass.simpleName)
        }
    }

    private fun addResult(result: Result) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(Color.rgb(38, 38, 38))
        }
        card.addView(TextView(this).apply {
            text = "● ${result.title}" + if (result.reachable) " — доступен" else " — ошибка"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (result.reachable) Color.rgb(100, 220, 130) else Color.rgb(255, 110, 110))
        })
        card.addView(TextView(this).apply {
            text = buildString {
                append(result.host)
                append("\nDNS: ")
                if (result.reachable) append("${result.addressCount} адрес(а), ${result.elapsedMs} мс")
                else append("не удалось выполнить проверку")
                if (result.httpCode != null) append("\nHTTPS: HTTP ${result.httpCode}")
                if (result.error != null) append("\nОшибка: ${result.error}")
            }
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(5), 0, 0)
        })
        results.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private data class Check(val title: String, val host: String)
    private data class Result(
        val title: String,
        val host: String,
        val reachable: Boolean,
        val addressCount: Int,
        val elapsedMs: Long,
        val httpCode: Int?,
        val error: String?
    )
}
