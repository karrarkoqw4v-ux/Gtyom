package com.alfarabi.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import java.util.concurrent.TimeUnit

/** الإشعارات: فحص دوري بالخلفية للجديد (درجات، غيابات، تحاضير، إعلانات، رسائل الكروب) */
object Notify {
    private const val CH = "afn_main"

    fun schedule(c: Context) {
        val req = PeriodicWorkRequestBuilder<CheckWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork("afn_check", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    private fun channel(c: Context) {
        if (Build.VERSION.SDK_INT >= 26) c.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CH, "إشعارات المدرسة", NotificationManager.IMPORTANCE_HIGH))
    }

    fun show(c: Context, id: Int, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        channel(c)
        val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(c, CH).setSmallIcon(R.mipmap.ic_launcher).setContentTitle(title).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setAutoCancel(true).setContentIntent(pi).setPriority(NotificationCompat.PRIORITY_HIGH).build()
        try { NotificationManagerCompat.from(c).notify(id, n) } catch (_: SecurityException) {}
    }

    /** يقارن بآخر ما شافه المستخدم؛ أول مرة يحفظ الحالة بدون إشعارات (حتى ما تنهال القديمة) */
    fun check(c: Context) {
        val a = Store.session(c) ?: return
        val p = Store.prefs(c)
        if (!Store.refreshRecs(c)) return
        Store.refreshSchool(c)
        val first = !p.contains("n_seen_rec")
        val seenRec = p.getLong("n_seen_rec", 0); val seenAnn = p.getLong("n_seen_ann", 0); val seenMsg = p.getLong("n_seen_msg", 0)
        var maxRec = seenRec; var maxAnn = seenAnn; var maxMsg = seenMsg
        val me = who(a)
        for (r in Store.recs) {
            if (r.ts <= seenRec) continue
            maxRec = maxOf(maxRec, r.ts); if (first) continue
            when {
                r.k == "g" && a.role != "teacher" && Match.same(me, r.s("n")) -> show(c, r.id.hashCode(), "درجة جديدة · " + r.s("s"), "${r.s("v")}" + (if (r.s("ex").isNotEmpty()) " — " + r.s("ex") else ""))
                r.k == "a" && a.role != "teacher" && Match.same(me, r.s("n")) -> show(c, r.id.hashCode(), "تسجيل غياب", "غياب يوم " + r.s("d"))
                r.k == "lp" && a.role != "teacher" && Match.gradeEq(a.grade, r.s("gr")) -> show(c, r.id.hashCode(), "تحضير جديد · " + r.s("s"), r.s("title"))
                r.k == "imp" -> show(c, r.id.hashCode(), r.s("title").ifEmpty { "تبليغ مهم" }, r.s("body"))
            }
        }
        for (n in annsFor(a)) {
            if (n.ts <= seenAnn) continue
            maxAnn = maxOf(maxAnn, n.ts); if (!first) show(c, ("a" + n.id).hashCode(), "إعلان: " + n.title, n.desc)
        }
        val room = if (a.role == "parent") "p" else a.grade
        if (room.isNotEmpty() && p.getBoolean("n_chat", true)) ChatApi.load(c, room, 15)?.let { ms ->
            val news = ms.filter { it.ts > seenMsg && it.uid != a.uid }
            ms.maxOfOrNull { it.ts }?.let { maxMsg = maxOf(maxMsg, it) }
            if (!first && news.isNotEmpty()) show(c, 7001, ChatApi.roomName(room), if (news.size == 1) news[0].name + ": " + news[0].text.ifEmpty { "📷 صورة" } else "${news.size} رسائل جديدة")
        }
        p.edit().putLong("n_seen_rec", maxRec).putLong("n_seen_ann", maxAnn).putLong("n_seen_msg", maxMsg).apply()
    }
}

class CheckWorker(c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result { try { Notify.check(applicationContext) } catch (_: Throwable) {}; return Result.success() }
}
