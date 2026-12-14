package br.com.arsoftwaredevelopment.stivestickers.data

/**
 * Limites exigidos pelo WhatsApp para pacotes de figurinhas de terceiros.
 * (Os mesmos valores aparecem no contrato público do WhatsApp e foram
 * confirmados na análise dos apps de referência — ver docs/REVERSE_ENGINEERING.md.)
 */
object StickerLimits {
    const val MIN_STICKERS = 3
    const val MAX_STICKERS = 30
    const val STICKER_SIZE_PX = 512
    const val STATIC_MAX_BYTES = 100 * 1024
    const val ANIMATED_MAX_BYTES = 500 * 1024
    const val TRAY_SIZE_PX = 96
    const val TRAY_MAX_BYTES = 50 * 1024
    const val MAX_EMOJIS = 3
    const val NAME_MAX_CHARS = 128
}

data class Sticker(
    val fileName: String,
    val emojis: List<String>,
    /** Som opcional (.opus ou .m4a), na mesma pasta da figurinha; toca ao tocar nela no WhatsApp. */
    val soundFileName: String? = null,
)

data class StickerPack(
    val id: String,
    val name: String,
    val publisher: String,
    val trayFileName: String?,
    val imageDataVersion: Int,
    val createdAt: Long,
    val stickers: List<Sticker>,
    /** Pacotes do WhatsApp são todos estáticos ou todos animados, nunca misturados. */
    val animated: Boolean = false,
) {
    val canSendToWhatsApp: Boolean get() = stickers.size >= StickerLimits.MIN_STICKERS && trayFileName != null
    val hasSounds: Boolean get() = stickers.any { it.soundFileName != null }
    val isFull: Boolean get() = stickers.size >= StickerLimits.MAX_STICKERS
}
