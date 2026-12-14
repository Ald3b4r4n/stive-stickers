package br.com.arsoftwaredevelopment.stivestickers.data

import android.content.Context
import br.com.arsoftwaredevelopment.stivestickers.image.ImageUtils
import br.com.arsoftwaredevelopment.stivestickers.sound.StickerSound
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Armazena os pacotes em arquivos locais:
 *   files/packs/<id>/pack.json
 *   files/packs/<id>/<figurinha>.webp
 *   files/packs/<id>/<som>.opus (ou .m4a)
 *   files/packs/<id>/tray_<versão>.png
 *
 * É inicializado tanto pelo Application quanto pelo ContentProvider
 * (o provider pode ser criado antes do Application quando o WhatsApp consulta o app).
 */
object PackRepository {

    private lateinit var root: File
    private val lock = Any()
    private val _packs = MutableStateFlow<List<StickerPack>>(emptyList())
    val packs: StateFlow<List<StickerPack>> = _packs.asStateFlow()

    fun init(context: Context) = synchronized(lock) {
        if (::root.isInitialized) return@synchronized
        root = File(context.applicationContext.filesDir, "packs").apply { mkdirs() }
        reload()
    }

    fun packDir(packId: String): File = File(root, sanitize(packId))

    fun stickerFile(packId: String, fileName: String): File = File(packDir(packId), sanitize(fileName))

    fun get(packId: String): StickerPack? = _packs.value.firstOrNull { it.id == packId }

    /** Lê do disco (usado pelo ContentProvider, que pode rodar em outra thread). */
    fun snapshot(): List<StickerPack> = synchronized(lock) { _packs.value }

    fun createPack(name: String, publisher: String, animated: Boolean = false): StickerPack = synchronized(lock) {
        val id = "pack_" + UUID.randomUUID().toString().replace("-", "").take(12)
        val pack = StickerPack(
            id = id,
            name = name.trim().take(StickerLimits.NAME_MAX_CHARS),
            publisher = publisher.trim().take(StickerLimits.NAME_MAX_CHARS),
            trayFileName = null,
            imageDataVersion = 1,
            createdAt = System.currentTimeMillis(),
            stickers = emptyList(),
            animated = animated,
        )
        packDir(id).mkdirs()
        write(pack)
        reload()
        pack
    }

    fun updatePackInfo(packId: String, name: String, publisher: String) = mutate(packId) {
        it.copy(
            name = name.trim().take(StickerLimits.NAME_MAX_CHARS),
            publisher = publisher.trim().take(StickerLimits.NAME_MAX_CHARS),
            imageDataVersion = it.imageDataVersion + 1,
        )
    }

    fun deletePack(packId: String) = synchronized(lock) {
        packDir(packId).deleteRecursively()
        reload()
    }

    /** Adiciona uma figurinha já codificada em WebP 512x512, com som opcional. */
    fun addSticker(packId: String, webpBytes: ByteArray, emojis: List<String>, sound: StickerSound? = null) = mutate(packId) { pack ->
        require(!pack.isFull) { "Pacote cheio" }
        val fileName = "s_" + UUID.randomUUID().toString().replace("-", "").take(10) + ".webp"
        stickerFile(packId, fileName).writeBytes(webpBytes)
        val updated = pack.copy(
            stickers = pack.stickers + Sticker(fileName, emojis.take(StickerLimits.MAX_EMOJIS), sound?.let { writeSound(packId, it) }),
            imageDataVersion = pack.imageDataVersion + 1,
        )
        if (updated.trayFileName == null) writeTray(updated, fileName) else updated
    }

    fun deleteSticker(packId: String, fileName: String) = deleteStickers(packId, setOf(fileName))

    /** Exclui várias figurinhas de uma vez (uma única atualização para o WhatsApp). */
    fun deleteStickers(packId: String, fileNames: Set<String>) = mutate(packId) { pack ->
        if (fileNames.isEmpty()) return@mutate pack
        fileNames.forEach { stickerFile(packId, it).delete() }
        pack.stickers.filter { it.fileName in fileNames }.forEach { s -> s.soundFileName?.let { stickerFile(packId, it).delete() } }
        val remaining = pack.stickers.filterNot { it.fileName in fileNames }
        val updated = pack.copy(stickers = remaining, imageDataVersion = pack.imageDataVersion + 1)
        when {
            remaining.isEmpty() -> {
                pack.trayFileName?.let { stickerFile(packId, it).delete() }
                updated.copy(trayFileName = null)
            }
            else -> writeTray(updated, remaining.first().fileName)
        }
    }

    fun setTrayFromSticker(packId: String, fileName: String) = mutate(packId) { pack ->
        writeTray(pack.copy(imageDataVersion = pack.imageDataVersion + 1), fileName)
    }

    fun updateEmojis(packId: String, fileName: String, emojis: List<String>) = mutate(packId) { pack ->
        pack.copy(
            stickers = pack.stickers.map {
                if (it.fileName == fileName) it.copy(emojis = emojis.take(StickerLimits.MAX_EMOJIS)) else it
            },
            imageDataVersion = pack.imageDataVersion + 1,
        )
    }

    /** Coloca, troca ou (com null) remove o som de uma figurinha. */
    fun setSound(packId: String, fileName: String, sound: StickerSound?) = mutate(packId) { pack ->
        val old = pack.stickers.firstOrNull { it.fileName == fileName } ?: return@mutate pack
        val newName = sound?.let { writeSound(packId, it) }
        old.soundFileName?.let { stickerFile(packId, it).delete() }
        pack.copy(
            stickers = pack.stickers.map { if (it.fileName == fileName) it.copy(soundFileName = newName) else it },
            imageDataVersion = pack.imageDataVersion + 1,
        )
    }

    // ---------------------------------------------------------------------------------

    /** Grava o som com nome novo a cada troca, para o WhatsApp não reaproveitar o anterior. */
    private fun writeSound(packId: String, sound: StickerSound): String {
        val name = "a_" + UUID.randomUUID().toString().replace("-", "").take(10) + "." + sound.extension
        stickerFile(packId, name).writeBytes(sound.bytes)
        return name
    }

    /** O ícone (tray) do WhatsApp precisa ser PNG 96x96 com no máximo 50 KB. */
    private fun writeTray(pack: StickerPack, sourceSticker: String): StickerPack {
        val src = ImageUtils.decodeStickerFile(stickerFile(pack.id, sourceSticker)) ?: return pack
        // Nome muda a cada versão para o WhatsApp não reaproveitar o cache antigo.
        val newName = "tray_${pack.imageDataVersion}.png"
        stickerFile(pack.id, newName).writeBytes(ImageUtils.encodeTrayPng(src))
        pack.trayFileName?.takeIf { it != newName }?.let { stickerFile(pack.id, it).delete() }
        return pack.copy(trayFileName = newName)
    }

    private fun mutate(packId: String, block: (StickerPack) -> StickerPack) = synchronized(lock) {
        val current = read(packDir(packId)) ?: return@synchronized
        write(block(current))
        reload()
    }

    private fun reload() {
        val list = root.listFiles()
            ?.filter { it.isDirectory }
            ?.mapNotNull { read(it) }
            ?.sortedByDescending { it.createdAt }
            .orEmpty()
        _packs.value = list
    }

    private fun read(dir: File): StickerPack? = runCatching {
        val json = JSONObject(File(dir, "pack.json").readText())
        val arr = json.getJSONArray("stickers")
        StickerPack(
            id = json.getString("id"),
            name = json.getString("name"),
            publisher = json.optString("publisher"),
            trayFileName = json.optString("tray").takeIf { it.isNotBlank() },
            imageDataVersion = json.optInt("imageDataVersion", 1),
            createdAt = json.optLong("createdAt"),
            animated = json.optBoolean("animated", false),
            stickers = (0 until arr.length()).map { i ->
                val s = arr.getJSONObject(i)
                val e = s.optJSONArray("emojis") ?: JSONArray()
                Sticker(
                    s.getString("file"), (0 until e.length()).map { e.getString(it) },
                    s.optString("sound").takeIf { it.isNotBlank() },
                )
            },
        )
    }.getOrNull()

    private fun write(pack: StickerPack) {
        val json = JSONObject()
            .put("id", pack.id)
            .put("name", pack.name)
            .put("publisher", pack.publisher)
            .put("tray", pack.trayFileName ?: "")
            .put("imageDataVersion", pack.imageDataVersion)
            .put("createdAt", pack.createdAt)
            .put("animated", pack.animated)
            .put("stickers", JSONArray().apply {
                pack.stickers.forEach {
                    put(
                        JSONObject().put("file", it.fileName).put("emojis", JSONArray(it.emojis))
                            .put("sound", it.soundFileName ?: "")
                    )
                }
            })
        val dir = packDir(pack.id).apply { mkdirs() }
        val tmp = File(dir, "pack.json.tmp")
        tmp.writeText(json.toString())
        tmp.renameTo(File(dir, "pack.json")) || run { File(dir, "pack.json").writeText(json.toString()); true }
    }

    private fun sanitize(name: String) = name.replace(Regex("[^A-Za-z0-9_.-]"), "_")
}
