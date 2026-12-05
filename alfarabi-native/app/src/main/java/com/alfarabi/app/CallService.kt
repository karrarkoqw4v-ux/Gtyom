package com.alfarabi.app

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager

/** خدمة أمامية تبقي المكالمة شغالة (صوت + شبكة) حتى لو طلعت من التطبيق أو انطفت الشاشة */
class CallService : Service() {
    private var wl: PowerManager.WakeLock? = null
    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "stop") { release(); stopForegroundCompat(); stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("calllive", "المكالمة الجارية", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 7, packageManager.getLaunchIntentForPackage(packageName)?.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = (if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "calllive") else @Suppress("DEPRECATION") Notification.Builder(this))
            .setSmallIcon(R.drawable.ic_stat_school).setContentTitle("مكالمة جارية").setContentText("اضغط للعودة للمكالمة").setOngoing(true).setContentIntent(open).build()
        try {
            if (Build.VERSION.SDK_INT >= 30) startForeground(7001, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE) else startForeground(7001, n)
        } catch (_: Throwable) { try { startForeground(7001, n) } catch (_: Throwable) { stopSelf(); return START_NOT_STICKY } }
        try { wl = (getSystemService(Context.POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "alfarabi:call").also { it.acquire(4 * 3600_000L) } } catch (_: Throwable) {}
        return START_NOT_STICKY
    }
    private fun release() { try { wl?.takeIf { it.isHeld }?.release() } catch (_: Throwable) {}; wl = null }
    @Suppress("DEPRECATION") private fun stopForegroundCompat() { if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE) else stopForeground(true) }
    override fun onDestroy() { release(); super.onDestroy() }
    companion object {
        fun start(c: Context?) { c ?: return; try { val i = Intent(c, CallService::class.java); if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i) } catch (_: Throwable) {} }
        fun stop(c: Context?) { c ?: return; try { c.startService(Intent(c, CallService::class.java).setAction("stop")) } catch (_: Throwable) {} }
    }
}
