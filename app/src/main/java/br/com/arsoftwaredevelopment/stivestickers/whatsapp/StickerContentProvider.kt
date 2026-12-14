package br.com.arsoftwaredevelopment.stivestickers.whatsapp

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import br.com.arsoftwaredevelopment.stivestickers.BuildConfig
import br.com.arsoftwaredevelopment.stivestickers.data.PackRepository
import br.com.arsoftwaredevelopment.stivestickers.data.StickerPack
import java.io.FileNotFoundException

/**
 * Contrato de importação de figurinhas do WhatsApp.
 *
 * O WhatsApp (que possui a permissão com.whatsapp.sticker.READ) consulta:
 *   content://<authority>/metadata                     -> todos os pacotes
 *   content://<authority>/metadata/<id>                -> um pacote
 *   content://<authority>/stickers/<id>                -> figurinhas do pacote
 *   content://<authority>/stickers_asset/<id>/<arquivo> -> bytes (webp/png e sons opus/m4a)
 *
 * Os nomes de colunas abaixo são os mesmos observados nos ContentProviders dos apps
 * de referência analisados com o REA (ver docs/REVERSE_ENGINEERING.md).
 */
class StickerContentProvider : ContentProvider() {

    companion object {
        val AUTHORITY: String = BuildConfig.APPLICATION_ID + ".stickercontentprovider"

        private const val METADATA = "metadata"
        private const val STICKERS = "stickers"
        private const val STICKERS_ASSET = "stickers_asset"

        private const val CODE_ALL_METADATA = 1
        private const val CODE_SINGLE_METADATA = 2
        private const val CODE_STICKERS = 3
        private const val CODE_ASSET = 4

        // Colunas de metadados do pacote
        const val STICKER_PACK_IDENTIFIER = "sticker_pack_identifier"
        const val STICKER_PACK_NAME = "sticker_pack_name"
        const val STICKER_PACK_PUBLISHER = "sticker_pack_publisher"
        const val STICKER_PACK_ICON = "sticker_pack_icon"
        const val ANDROID_STORE_LINK = "android_play_store_link"
        const val IOS_APP_LINK = "ios_app_download_link"
        const val PUBLISHER_EMAIL = "sticker_pack_publisher_email"
        const val PUBLISHER_WEBSITE = "sticker_pack_publisher_website"
        const val PRIVACY_POLICY_WEBSITE = "sticker_pack_privacy_policy_website"
        const val LICENSE_AGREEMENT_WEBSITE = "sticker_pack_license_agreement_website"
        const val IMAGE_DATA_VERSION = "image_data_version"
        const val AVOID_CACHE = "whatsapp_will_not_cache_stickers"
        const val ANIMATED_STICKER_PACK = "animated_sticker_pack"

        // Colunas de figurinhas
        const val STICKER_FILE_NAME = "sticker_file_name"
        const val STICKER_FILE_EMOJI = "sticker_emoji"
        /** Som opcional da figurinha (WhatsApp 2.26.48.10+); versões antigas ignoram a coluna. */
        const val STICKER_SOUND_FILE_NAME = "sticker_sound_file_name"
    }

    private val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(AUTHORITY, METADATA, CODE_ALL_METADATA)
        addURI(AUTHORITY, "$METADATA/*", CODE_SINGLE_METADATA)
        addURI(AUTHORITY, "$STICKERS/*", CODE_STICKERS)
        addURI(AUTHORITY, "$STICKERS_ASSET/*/*", CODE_ASSET)
    }

    override fun onCreate(): Boolean {
        PackRepository.init(requireNotNull(context))
        return true
    }

    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?,
    ): Cursor = when (matcher.match(uri)) {
        CODE_ALL_METADATA -> packsCursor(uri, PackRepository.snapshot())
        CODE_SINGLE_METADATA -> packsCursor(uri, PackRepository.snapshot().filter { it.id == uri.lastPathSegment })
        CODE_STICKERS -> stickersCursor(uri)
        else -> throw IllegalArgumentException("URI desconhecida: $uri")
    }

    private fun packsCursor(uri: Uri, packs: List<StickerPack>): Cursor {
        val cursor = MatrixCursor(
            arrayOf(
                STICKER_PACK_IDENTIFIER, STICKER_PACK_NAME, STICKER_PACK_PUBLISHER, STICKER_PACK_ICON,
                ANDROID_STORE_LINK, IOS_APP_LINK, PUBLISHER_EMAIL, PUBLISHER_WEBSITE,
                PRIVACY_POLICY_WEBSITE, LICENSE_AGREEMENT_WEBSITE, IMAGE_DATA_VERSION,
                AVOID_CACHE, ANIMATED_STICKER_PACK,
            )
        )
        val repoUrl = "https://github.com/${BuildConfig.GITHUB_REPO}"
        packs.filter { it.trayFileName != null }.forEach { p ->
            cursor.newRow()
                .add(p.id)
                .add(p.name)
                .add(p.publisher)
                .add(p.trayFileName)
                .add("") // link da Play Store (o app é distribuído pelo GitHub)
                .add("")
                .add("")
                .add(BuildConfig.COMPANY_SITE)
                .add("$repoUrl#privacidade--privacy")
                .add("$repoUrl/blob/main/LICENSE")
                .add(p.imageDataVersion.toString())
                .add(0)
                .add(if (p.animated) 1 else 0)
        }
        cursor.setNotificationUri(requireNotNull(context).contentResolver, uri)
        return cursor
    }

    private fun stickersCursor(uri: Uri): Cursor {
        val cursor = MatrixCursor(arrayOf(STICKER_FILE_NAME, STICKER_FILE_EMOJI, STICKER_SOUND_FILE_NAME))
        val silent = WhatsAppHelper.soundsTurnedOff(requireNotNull(context), callingPackage)
        PackRepository.snapshot().firstOrNull { it.id == uri.lastPathSegment }?.let { pack ->
            pack.stickers.forEach { s ->
                // Um som que não abre faria o WhatsApp recusar o pacote inteiro.
                val sound = s.soundFileName?.takeIf { !silent && PackRepository.stickerFile(pack.id, it).length() > 0 }
                cursor.addRow(arrayOf(s.fileName, s.emojis.joinToString(","), sound))
            }
        }
        cursor.setNotificationUri(requireNotNull(context).contentResolver, uri)
        return cursor
    }

    override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor {
        if (matcher.match(uri) != CODE_ASSET) throw FileNotFoundException(uri.toString())
        val segments = uri.pathSegments
        if (segments.size != 3) throw FileNotFoundException(uri.toString())
        val packId = segments[1]
        val fileName = segments[2]
        val pack = PackRepository.get(packId) ?: throw FileNotFoundException("Pacote não encontrado")
        val allowed = pack.trayFileName == fileName ||
            pack.stickers.any { it.fileName == fileName || it.soundFileName == fileName }
        if (!allowed) throw FileNotFoundException("Arquivo não pertence ao pacote")
        val file = PackRepository.stickerFile(packId, fileName)
        if (!file.exists()) throw FileNotFoundException(file.name)
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        return AssetFileDescriptor(pfd, 0, file.length())
    }

    override fun getType(uri: Uri): String? = when (matcher.match(uri)) {
        CODE_ALL_METADATA -> "vnd.android.cursor.dir/vnd.$AUTHORITY.$METADATA"
        CODE_SINGLE_METADATA -> "vnd.android.cursor.item/vnd.$AUTHORITY.$METADATA"
        CODE_STICKERS -> "vnd.android.cursor.dir/vnd.$AUTHORITY.$STICKERS"
        CODE_ASSET -> when (uri.lastPathSegment.orEmpty().substringAfterLast('.')) {
            "png" -> "image/png"
            "opus" -> "audio/ogg"
            "m4a" -> "audio/mp4"
            else -> "image/webp"
        }
        else -> null
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException()

    override fun update(
        uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException()
}
