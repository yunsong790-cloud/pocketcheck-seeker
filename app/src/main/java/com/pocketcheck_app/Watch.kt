package com.pocketcheck_app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class WatchItem(
    val address: String,
    val symbol: String,
    val name: String,
    val lastPrice: Double?,
    val lastScore: Int?,
    val alertPct: Double = 10.0,
    val poolAddress: String? = null,
)

object WatchStore {
    private val lock = Any()
    private const val PREFS = "pocketcheck_watch"
    private const val KEY = "items"

    fun load(context: Context): List<WatchItem> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        val arr = try { JSONArray(raw) } catch (e: Exception) { return emptyList() }
        return (0 until arr.length()).mapNotNull { i -> try {
            val o = arr.getJSONObject(i)
            WatchItem(
                address = o.getString("address"),
                symbol = o.optString("symbol", "?"),
                name = o.optString("name", ""),
                lastPrice = if (o.has("lastPrice") && !o.isNull("lastPrice")) o.getDouble("lastPrice") else null,
                lastScore = if (o.has("lastScore") && !o.isNull("lastScore")) o.getInt("lastScore") else null,
                alertPct = o.optDouble("alertPct", 10.0),
                poolAddress = o.optString("poolAddress").takeIf { it.isNotBlank() },
            )
        } catch (e: Exception) { null } }
    }

    fun save(context: Context, items: List<WatchItem>) {
        val arr = JSONArray()
        items.forEach {
            arr.put(JSONObject().apply {
                put("address", it.address)
                put("symbol", it.symbol)
                put("name", it.name)
                it.lastPrice?.let { p -> put("lastPrice", p) }
                it.lastScore?.let { s -> put("lastScore", s) }
                put("alertPct", it.alertPct)
                it.poolAddress?.let { pa -> put("poolAddress", pa) }
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, arr.toString()).apply()
    }

    fun upsert(context: Context, item: WatchItem): List<WatchItem> = synchronized(lock) {
        val items = load(context).filter { it.address != item.address } + item
        save(context, items)
        items
    }

    fun remove(context: Context, address: String): List<WatchItem> = synchronized(lock) {
        val items = load(context).filter { it.address != address }
        save(context, items)
        items
    }

    // Merge background results into the CURRENT list: user adds/removes made
    // during the background check are preserved.
    fun mergeBackground(context: Context, updated: List<WatchItem>): List<WatchItem> = synchronized(lock) {
        val byAddr = updated.associateBy { it.address }
        val merged = load(context).map { current ->
            val u = byAddr[current.address]
            if (u != null && u.poolAddress == current.poolAddress) u else current
        }
        save(context, merged)
        merged
    }
}

// Background checker: re-scores watched tokens every ~30 min and notifies
// when price moves past the user's threshold or the risk score drops hard.
// This is the "alerts that actually arrive" part — it only makes sense on a phone.
class WatchWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val items = WatchStore.load(applicationContext)
        if (items.isEmpty()) return Result.success()
        val updated = items.map { item ->
            try {
                val report = Api.tokenReport(item.address, item.poolAddress)
                if (report.poolsFetchFailed || report.requestedPoolUnavailable) return@map item
                val risk = scoreToken(report)
                val oldPrice = item.lastPrice
                val newPrice = report.priceUsd
                if (oldPrice != null && newPrice != null && oldPrice > 0) {
                    val move = (newPrice - oldPrice) / oldPrice * 100
                    if (abs(move) >= item.alertPct) {
                        notify(item.address,
                            "${item.symbol} moved ${fmtPct(move)}",
                            "Now ${fmtUsd(newPrice)} · PocketCheck score ${risk.score}/100. Tap to re-check before you act."
                        )
                    }
                }
                val oldScore = item.lastScore
                val unknownCount = risk.evidence.count { it.status == EvidenceStatus.UNKNOWN }
                if (oldScore != null && unknownCount < 6 && risk.score <= oldScore - 15) {
                    notify(item.address,
                        "${item.symbol} risk score dropped",
                        "Score ${oldScore} → ${risk.score}. ${risk.verdict}"
                    )
                }
                item.copy(lastPrice = newPrice ?: item.lastPrice, lastScore = risk.score)
            } catch (e: Exception) {
                item
            }
        }
        WatchStore.mergeBackground(applicationContext, updated)
        return Result.success()
    }

    private fun notify(address: String, title: String, text: String) {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            "pocketcheck_alerts", "PocketCheck alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("token_address", address)
        }
        val pending = PendingIntent.getActivity(
            applicationContext, address.hashCode(), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, "pocketcheck_alerts")
            .setContentIntent(pending)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(applicationContext)
                .notify((address + title).hashCode(), notification)
        } catch (e: SecurityException) {
            // Notification permission not granted yet; alerts start once it is.
        }
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WatchWorker>(30, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "pocketcheck_watch", ExistingPeriodicWorkPolicy.KEEP, request
            )
        }
    }
}
