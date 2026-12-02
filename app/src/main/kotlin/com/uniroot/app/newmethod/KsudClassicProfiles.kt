package com.uniroot.app.newmethod

import android.content.Context
import java.io.File

/**
 * Profils ksud CLASSIC de la new méthode — le miroir de KsudNextProfiles
 * pour la flavor KernelSU classic.
 *
 * DEUX SOURCES :
 *  1. EMBARQUÉ — le ksud universal de l'APK (df/ksud-new-classic), toujours
 *     présent, id "bundled-universal".
 *  2. DYNAMIQUE — filesDir/ksud-classic-latest : le ksud téléchargé + patché
 *     par DfKsudUpdater (bouton « Update ksud classic »). Le tag de la
 *     release vit dans ksud-classic-latest.tag. Un seul slot dynamique : un
 *     nouveau téléchargement remplace le précédent.
 *
 * DFBridge.stageKsud stage selectedFile() si le profil choisi est dynamique,
 * sinon l'asset embarqué.
 */
object KsudClassicProfiles {

    private const val PREFS = "uniroot_prefs"
    private const val PREF_KEY = "ksud_classic_profile"
    private const val MODE = Context.MODE_PRIVATE

    const val BACKSLASHXX_ID = "3.3.1-65-backslashxx"
    private const val BACKSLASHXX_ASSET = "df/ksud-classic/3.3.1-65-backslashxx"
    private const val BUNDLED_UNIVERSAL_ASSET = "df/ksud-new-classic"

    data class ClassicProfile(
        val id: String,       // "bundled-universal", "3.3.1-65-backslashxx", or dynamic version
        val label: String,    // affichage bande
        val note: String,     // description
        val dynamic: Boolean, // true = téléchargé (ksud-classic-latest)
        val asset: String = BUNDLED_UNIVERSAL_ASSET,
        val supportsSoftRebootFlag: Boolean = true,
    )

    fun latestFile(context: Context): File = File(context.filesDir, "ksud-classic-latest")

    private fun markerFile(context: Context): File = File(context.filesDir, "ksud-classic-latest.tag")

    /** "3.3.0-32601" — written by the updater, used as the profile label. */
    private fun nameFile(context: Context): File = File(context.filesDir, "ksud-classic-latest.name")

    private fun latestName(context: Context): String? =
        nameFile(context).takeIf { it.isFile }?.readText()?.trim()?.takeIf { it.isNotEmpty() }

    private fun latestTag(context: Context): String? =
        markerFile(context).takeIf { it.isFile }?.readText()?.trim()?.takeIf { it.isNotEmpty() }

    /** Profils classic : le dynamique (s'il existe) d'abord, puis les embarqués. */
    fun list(context: Context): List<ClassicProfile> {
        val out = ArrayList<ClassicProfile>()
        val tag = latestTag(context)
        if (tag != null && latestFile(context).isFile) {
            // Profile id = "version-5-digit-code" (e.g. "3.3.0-32601"),
            // fallback on the bare version when the name file is absent.
            val name = latestName(context) ?: tag.removePrefix("v")
            out.add(ClassicProfile(
                id = name,
                label = name,
                note = "official ksud $tag + Samsung KDP+DEFEX kos - patched on device",
                dynamic = true))
        }
        out.add(ClassicProfile(
            id = BACKSLASHXX_ID,
            label = "3.3.1-65+ (backslashxx)",
            note = "Samsung KDP + arm64 branch patch (selinux_hide + avc_spoof)",
            dynamic = false,
            asset = BACKSLASHXX_ASSET,
            supportsSoftRebootFlag = false))
        out.add(ClassicProfile(
            id = "bundled-universal",
            label = "Bundled universal",
            note = "the ksud bundled in the APK",
            dynamic = false,
            asset = BUNDLED_UNIVERSAL_ASSET,
            supportsSoftRebootFlag = true))
        return out
    }

    fun selectedId(context: Context): String =
        context.getSharedPreferences(PREFS, MODE).getString(PREF_KEY, "") ?: ""

    /** Sélection persistée, sinon le premier de la liste. */
    fun selected(context: Context): ClassicProfile? =
        list(context).firstOrNull { it.id == selectedId(context) } ?: list(context).firstOrNull()

    fun setSelected(context: Context, id: String) {
        context.getSharedPreferences(PREFS, MODE).edit().putString(PREF_KEY, id).apply()
    }

    /**
     * Fichier à stager pour le profil choisi — null = profil embarqué
     * (DFBridge stage alors selectedAsset(context)).
     */
    @JvmStatic
    fun selectedFile(context: Context): File? {
        val p = selected(context) ?: return null
        return if (p.dynamic && latestFile(context).isFile) latestFile(context) else null
    }

    /** Bundled asset path for the active non-dynamic classic profile. */
    @JvmStatic
    fun selectedAsset(context: Context): String {
        val p = selected(context) ?: return BUNDLED_UNIVERSAL_ASSET
        return p.asset
    }

    /** False for newer ksud builds (like v3.3.1-65+) that removed --soft-reboot from late-load. */
    @JvmStatic
    fun supportsSoftRebootFlag(context: Context): Boolean {
        val p = selected(context) ?: return true
        return p.supportsSoftRebootFlag
    }

    /** Enregistre le résultat de l'updater et le SÉLECTIONNE. */
    fun selectLatest(context: Context, name: String, note: String) {
        nameFile(context).writeText(name)
        setSelected(context, name)
    }

    /** Supprime le ksud téléchargé (fichier + tag) et rebascule sur l'embarqué. */
    fun deleteLatest(context: Context): Boolean {
        val f = latestFile(context)
        val existed = f.isFile
        f.delete()
        markerFile(context).delete()
        nameFile(context).delete()
        setSelected(context, "bundled-universal")
        return existed
    }
}
