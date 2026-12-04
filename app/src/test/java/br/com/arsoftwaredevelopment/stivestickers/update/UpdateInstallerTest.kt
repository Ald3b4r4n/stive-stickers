package br.com.arsoftwaredevelopment.stivestickers.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UpdateInstallerTest {
    private val hash = "8b1c2ba31300bf1f2f2d46907754379fb62ed2b7403952f6e4cf30d009472ec3"

    @Test fun parsesShaSumFormat() =
        assertEquals(hash, UpdateInstaller.parseSha256("$hash  StiveStickers-v1.1.0.apk\n"))

    @Test fun normalizesUppercase() =
        assertEquals(hash, UpdateInstaller.parseSha256(hash.uppercase()))

    @Test fun rejectsGarbage() = assertNull(UpdateInstaller.parseSha256("<html>Not Found</html>"))

    @Test fun rejectsShortHash() = assertNull(UpdateInstaller.parseSha256("abc123  file.apk"))

    @Test fun hashesKnownVector() = assertEquals(
        "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
        UpdateInstaller.sha256Hex("abc".toByteArray()),
    )
}
