package com.uniroot.app.newmethod

import android.content.Context
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Le moteur new méthode ÉPROUVÉ (base 4.4.7/4.4.8, validé on-device avec le
 * ksud Next 3.4.0) : port DFRoot — libexp / libexpnext, APIs publiques IpSec,
 * ksud bind-mounté par le natif. Même signature que GhostSamRunner.run pour
 * un échange de moteur sans toucher aux appelants (MainActivity, boot
 * receiver).
 *
 * Le ksud stagé suit la sélection de l'accueil : custom > profil
 * (KsudNextProfiles : 3.3.0 / 3.4.0…) > fallback df/ksud-new-next — voir
 * DFBridge.stageKsud.
 *
 * Progression : la barre avance EN CONTINU pendant le natif (ticker +1 palier
 * toutes les 700 ms jusqu'à 90) et saute en avant à chaque jalon réel rapporté
 * par le moteur (SA IpSec, SPI, ksud stagé) — l'étape courante s'affiche,
 * plus de barre figée qui saute à 100.
 */
object DfEngine {

    @Volatile private var stage: String = "Loading DF engine…"
    private val milestone = AtomicInteger(12)

    private fun advanceMilestoneTo(target: Int) {
        milestone.updateAndGet { current -> if (current < target) target else current }
    }

    fun run(
        context: Context,
        ksuNext: Boolean,
        softReboot: Boolean,
        onLog: (String) -> Unit,
        onProgress: (Int, String) -> Unit,
    ): Int = run(
        context = context,
        flavor = if (ksuNext) "kernelsu_next" else "kernelsu",
        softReboot = softReboot,
        onLog = onLog,
        onProgress = onProgress,
    )

    fun run(
        context: Context,
        flavor: String,
        softReboot: Boolean,
        onLog: (String) -> Unit,
        onProgress: (Int, String) -> Unit,
    ): Int {
        val done = AtomicBoolean(false)
        stage = "Loading DF engine…"
        milestone.set(12)
        onProgress(milestone.get(), stage)

        df.root.DFBridge.load(flavor)
        val flavorLabel = when (flavor) {
            "kernelsu_next" -> "KernelSU Next"
            "sukisu_nova" -> "SukiSU-Nova"
            "yukisu" -> "YukiSU"
            else -> "KernelSU"
        }
        stage = "DF engine ready ($flavorLabel)"
        milestone.set(25)
        onProgress(milestone.get(), stage)

        // Creeping bar while the native works — the wait is VISIBLE.
        val ticker = Thread({
            while (!done.get()) {
                val cur = milestone.getAndUpdate { if (it < 90) it + 1 else it }
                onProgress(cur, stage)
                runCatching { Thread.sleep(700) }
            }
        }, "df-progress").apply { isDaemon = true; start() }

        val rc = try {
            df.root.DFBridge.run(context, flavor, softReboot, object : df.root.IReporter {
                override fun report(msg: String?) {
                    if (msg.isNullOrBlank()) return
                    onLog(msg)
                    val line = msg.trim()
                    when {
                        line.startsWith("encap port") -> {
                            stage = "IpSec SA allocated…"; advanceMilestoneTo(45)
                        }
                        line.startsWith("spi:") -> {
                            stage = "SPI ready, transform in place…"; advanceMilestoneTo(52)
                        }
                        line.startsWith("staged") -> {
                            stage = "ksud staged, arming exploit…"; advanceMilestoneTo(62)
                        }
                        line.startsWith("exception") -> {
                            stage = "Engine error (see log)"; milestone.set(92)
                        }
                    }
                }
            })
        } finally {
            done.set(true)
            ticker.join(1500)
        }
        onProgress(100, if (rc == 0) "Phone rooted ✓" else "Failed (engine rc=$rc) - see log")
        return rc
    }
}
