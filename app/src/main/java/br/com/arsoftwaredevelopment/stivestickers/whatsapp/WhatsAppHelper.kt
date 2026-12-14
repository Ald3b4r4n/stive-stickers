package br.com.arsoftwaredevelopment.stivestickers.whatsapp

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import br.com.arsoftwaredevelopment.stivestickers.data.StickerPack

/** Integração com WhatsApp e WhatsApp Business. */
object WhatsAppHelper {

    const val CONSUMER = "com.whatsapp"
    const val BUSINESS = "com.whatsapp.w4b"

    private const val ACTION_ENABLE = "com.whatsapp.intent.action.ENABLE_STICKER_PACK"
    private const val EXTRA_ID = "sticker_pack_id"
    private const val EXTRA_AUTHORITY = "sticker_pack_authority"
    private const val EXTRA_NAME = "sticker_pack_name"
    const val EXTRA_VALIDATION_ERROR = "validation_error"

    fun isInstalled(context: Context, pkg: String): Boolean = try {
        val info = context.packageManager.getApplicationInfo(pkg, 0)
        info.enabled
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    /** Primeira versão do WhatsApp para Android que toca sons de figurinhas de outros apps. */
    private val SOUND_MIN_VERSION = listOf(2, 26, 48, 10)
    private const val PREFS = "whatsapp"

    private fun packageInfo(context: Context, pkg: String) =
        runCatching { context.packageManager.getPackageInfo(pkg, 0) }.getOrNull()

    /** A versão instalada de [pkg] é nova o bastante para tocar sons? */
    fun supportsSounds(context: Context, pkg: String): Boolean =
        isSoundVersion(packageInfo(context, pkg)?.versionName)

    internal fun isSoundVersion(version: String?): Boolean {
        val v = version?.split('.')?.map { p -> p.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 } ?: return false
        SOUND_MIN_VERSION.forEachIndexed { i, min ->
            val n = v.getOrElse(i) { 0 }
            if (n != min) return n > min
        }
        return true
    }

    /**
     * Há versões (o WhatsApp Business, por exemplo) que recusam o pacote inteiro quando ele tem
     * som. Nesse caso o usuário pode enviar sem som; a escolha vale só para a versão instalada,
     * então depois de atualizar o WhatsApp o som volta a ser enviado.
     */
    fun turnSoundsOff(context: Context, pkg: String) {
        val version = packageInfo(context, pkg)?.versionName ?: return
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("silent_$pkg", version).commit()
    }

    fun soundsTurnedOff(context: Context, pkg: String?): Boolean {
        if (pkg != CONSUMER && pkg != BUSINESS) return false
        val version = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("silent_$pkg", null) ?: return false
        return version == packageInfo(context, pkg)?.versionName
    }

    fun installedApps(context: Context): List<String> =
        listOf(CONSUMER, BUSINESS).filter { isInstalled(context, it) }

    /**
     * Pergunta ao WhatsApp se o pacote já foi adicionado (provider público
     * "sticker_whitelist_check" de cada app).
     */
    fun isPackAdded(context: Context, pkg: String, packId: String): Boolean = runCatching {
        val uri = Uri.Builder()
            .scheme("content")
            .authority("$pkg.provider.sticker_whitelist_check")
            .appendPath("is_whitelisted")
            .appendQueryParameter("authority", StickerContentProvider.AUTHORITY)
            .appendQueryParameter("identifier", packId)
            .build()
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            c.moveToFirst() && c.getInt(c.getColumnIndexOrThrow("result")) == 1
        } ?: false
    }.getOrDefault(false)

    fun isPackAddedAnywhere(context: Context, packId: String): Boolean =
        installedApps(context).let { apps -> apps.isNotEmpty() && apps.all { isPackAdded(context, it, packId) } }

    fun buildAddIntent(pack: StickerPack, pkg: String): Intent = Intent(ACTION_ENABLE).apply {
        putExtra(EXTRA_ID, pack.id)
        putExtra(EXTRA_AUTHORITY, StickerContentProvider.AUTHORITY)
        putExtra(EXTRA_NAME, pack.name)
        setPackage(pkg)
    }
}
