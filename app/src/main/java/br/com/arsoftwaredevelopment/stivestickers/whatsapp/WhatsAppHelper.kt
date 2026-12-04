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
