package com.uniroot.app.newmethod

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.util.Log

/**
 * Foreground service that runs the NEW method engine at boot — the SAME
 * process-priority pattern as the OLD method's AutoRootService (which does
 * survive boot on this phone). A bare receiver thread gets its process
 * trimmed during the boot memory pressure; a foreground service does not.
 *
 * The ENGINE IS UNTOUCHED (DfEngine / DFBridge / the proven 4.4.53 libs).
 * This service only orchestrates the boot run:
 *  1. wait for the credential storage (FBE unlocks at first unlock), ≤4 min
 *  2. settle, then run DfEngine; up to 2 attempts 60 s apart while /dev/df
 *     is absent (the boot storm races the first shots)
 *  3. a partial WakeLock keeps the CPU awake (the dirtyfrag6 trick)
 *  4. every line lands in new-method-boot.log AND logcat (tag UniRootNM)
 */
class DfBootService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        Thread({ runCatching { runBoot() } }, "uniroot-dfboot").start()
        return START_NOT_STICKY
    }

    private fun startAsForeground() {
        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL, "New method boot",
                        NotificationManager.IMPORTANCE_MIN))
            }
            val notif = Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle("UmamiRoot")
                .setContentText("Auto-start at boot…")
                .setOngoing(true)
                .build()
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun bootLog(line: String) {
        Log.i(TAG, line)
        runCatching {
            val dir = getExternalFilesDir(null) ?: return
            java.io.File(dir, "new-method-boot.log").appendText(line + "\n")
        }
    }

    /** Credential storage probe: FBE keeps it locked until first unlock. */
    private fun ceReadable(): Boolean = runCatching {
        val probe = java.io.File(filesDir, ".boot-probe")
        probe.writeText("x")
        probe.delete()
        true
    }.getOrDefault(false)

    private fun runBoot() {
        val wl = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "UniRoot:dfboot")
        runCatching { wl.acquire(600_000L) }
        try {
            val prefs = createDeviceProtectedStorageContext()
                .getSharedPreferences(NewMethodBootReceiver.PREFS, Context.MODE_PRIVATE)
            // Re-read before EVERY attempt: the flavor is a persisted preference
            // the user can change in the app while this service is retrying.
            // Capturing it once made a second attempt use the previous flavor's ksud.
            fun currentFlavor(): String {
                val next = prefs.getBoolean(NewMethodBootReceiver.PREF_NEXT, false)
                return prefs.getString(NewMethodBootReceiver.PREF_FLAVOR, null)
                    ?.takeIf { it.isNotBlank() }
                    ?.takeIf { it in setOf("kernelsu", "kernelsu_next", "sukisu_nova", "yukisu") }
                    ?: if (next) "kernelsu_next" else "kernelsu"
            }
            val softReboot = prefs.getBoolean(NewMethodBootReceiver.PREF_AUTO_SOFT_REBOOT, false)

            // 1. Wait for the first unlock (CE storage) — ≤4 min.
            var waited = 0
            while (!ceReadable() && waited < 240_000) {
                Thread.sleep(2_000)
                waited += 2_000
            }
            if (!ceReadable()) {
                bootLog("CE storage never unlocked — giving up this boot")
                return
            }

            // 2. Settle, then up to 2 attempts 60 s apart. The DirtyFrag payload
            //    leaves dirty pipe/slab state on a failed run, so more attempts on
            //    the same kernel boot make it worse, not better — the validated
            //    procedure is one run per boot, then reboot and run again.
            if (com.uniroot.app.engine.BootRootState.isRootedThisBoot(applicationContext)) {
                bootLog("already rooted this kernel boot (soft reboot) — skipping")
                return
            }
            Thread.sleep(8_000)
            for (attempt in 1..2) {
                if (com.uniroot.app.engine.BootRootState.isRootedThisBoot(applicationContext) ||
                    java.io.File("/dev/df").exists()
                ) {
                    bootLog("already hooked — root is up")
                    return
                }
                bootLog("=== boot attempt $attempt/2 (flavor=${currentFlavor()}) ===")
                val rc = DfEngine.run(applicationContext, currentFlavor(), softReboot, { msg ->
                    bootLog(msg.trim())
                }, { _, _ -> })
                bootLog("=== attempt $attempt rc=$rc ===")
                if (rc == 0) {
                    com.uniroot.app.engine.BootRootState.markRooted(
                        applicationContext,
                        currentFlavor(),
                    )
                    return
                }
                if (attempt < 2) {
                    Thread.sleep(60_000)
                    if (java.io.File("/dev/df").exists()) {
                        bootLog("hooked between attempts — done")
                        return
                    }
                }
            }
            bootLog("giving up after 2 attempts — REBOOT the phone, then run once from the app")
        } catch (t: Throwable) {
            Log.e(TAG, "boot run failed", t)
            bootLog("exception: ${t.javaClass.simpleName}: ${t.message}")
        } finally {
            runCatching { wl.release() }
            runCatching {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    companion object {
        private const val TAG = "UniRootNM"
        private const val CHANNEL = "dfboot"
        private const val NOTIF_ID = 1002
        fun start(context: Context) {
            runCatching {
                context.startForegroundService(Intent(context, DfBootService::class.java))
            }
        }
    }
}
