package com.alfarabi.app

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** حالة التطبيق: بالواجهة أو بالخلفية، والمحادثة المفتوحة حالياً (حتى ما يطلع إشعار لنفس المحادثة) */
object AppState {
    @Volatile var fg = false
    @Volatile var room: String? = null
    /** فتح من إشعار: kind + tag */
    var open by androidx.compose.runtime.mutableStateOf<Pair<String, String>?>(null)
    fun fromIntent(i: Intent?) { val k = i?.getStringExtra("kind") ?: return; open = k to (i.getStringExtra("tag") ?: "") }

    /** تشغيل خدمة الإشعارات بالخلفية (نفس النسخة القديمة: تبقى متصلة وتطلع الإشعارات حتى لو التطبيق مسدود) */
    fun startService(c: Context) {
        if (Store.session(c) == null) return
        try {
            val i = Intent(c, KeepAliveService::class.java)
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
        } catch (_: Throwable) { try { Sync.start(c) } catch (_: Throwable) {} }
    }
    fun stopService(c: Context) {
        try { c.startService(Intent(c, KeepAliveService::class.java).setAction(KeepAliveService.ACTION_STOP)) } catch (_: Throwable) {}
        Sync.stop()
    }
}

class KeepAliveService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            Sync.stop()
            if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else @Suppress("DEPRECATION") stopForeground(true)
            stopSelf(); return START_NOT_STICKY
        }
        val n = Notifier.keepAlive(this)
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(Notifier.ID_KEEP, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(Notifier.ID_KEEP, n)
        } catch (_: Throwable) { Sync.start(this); stopSelf(); return START_NOT_STICKY }
        Sync.start(this); Ctl.start(this)
        return START_STICKY
    }
    companion object { const val ACTION_STOP = "stop" }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { AppState.startService(c); GuardWorker.schedule(c) }
}

/** رد سريع من الإشعار: يرسل الرسالة مباشرة للمحادثة */
class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val tag = i.getStringExtra("tag") ?: return
        val text = android.app.RemoteInput.getResultsFromIntent(i)?.getCharSequence("reply")?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return
        val a = Store.session(c) ?: return
        val g = tag.removePrefix("chat:")
        val pr = goAsync()
        Thread {
            val ok = try { ChatApi.send(c, g, a, text) != null } catch (_: Throwable) { false }
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                if (ok) Notifier.addSelfReply(c, tag, text) else Toast.makeText(c, "ما انرسل الرد، تأكد من الإنترنت", Toast.LENGTH_LONG).show()
                pr.finish()
            }
        }.start()
    }
}

class MuteReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val name = i.getStringExtra("name") ?: return
        Notifier.mute(c, name); Notifier.cancel(c, i.getStringExtra("tag") ?: "")
        Toast.makeText(c, "تم كتم $name لمدة 8 ساعات", Toast.LENGTH_SHORT).show()
    }
}

class DeclineReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Notifier.cancel(c, "call")
        val r = goAsync()
        Thread { try { if (Call.active) android.os.Handler(android.os.Looper.getMainLooper()).post { Call.decline(c) } else {
            val a = Store.session(c); val g = i.getStringExtra("g") ?: ""; val cid = i.getStringExtra("cid") ?: ""
            if (a != null && g.isNotEmpty()) { val id = System.currentTimeMillis() * 1000; Net.put(c, "chat/g" + Net.okKey(g) + "/m$id", org.json.JSONObject().put("id", id).put("u", a.uid).put("n", a.name).put("c", "cd").put("cid", cid.toLongOrNull() ?: 0L).put("ts", System.currentTimeMillis()).toString()) }
        } } finally { r.finish() } }.start()
    }
}


/** حارس كل 15 دقيقة: يرجّع خدمة الإشعارات إذا النظام سكّرها، ويفحص التحديثات (سامسونج يقتل الخدمات بالخلفية) */
class GuardWorker(c: Context, p: androidx.work.WorkerParameters) : androidx.work.Worker(c, p) {
    override fun doWork(): Result {
        val c = applicationContext
        if (Store.session(c) == null) return Result.success()
        try { AppState.startService(c) } catch (_: Throwable) {}
        try { Sync.checkUpdate(c) } catch (_: Throwable) {}
        return Result.success()
    }
    companion object {
        fun schedule(c: Context) {
            try {
                val req = androidx.work.PeriodicWorkRequestBuilder<GuardWorker>(15, java.util.concurrent.TimeUnit.MINUTES)
                    .setConstraints(androidx.work.Constraints.Builder().setRequiredNetworkType(androidx.work.NetworkType.CONNECTED).build()).build()
                androidx.work.WorkManager.getInstance(c).enqueueUniquePeriodicWork("afn_guard", androidx.work.ExistingPeriodicWorkPolicy.KEEP, req)
            } catch (_: Throwable) {}
        }
    }
}
