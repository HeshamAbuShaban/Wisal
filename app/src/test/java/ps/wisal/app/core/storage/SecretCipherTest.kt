package ps.wisal.app.core.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SecretCipherTest {
    private val cipher = AndroidKeyStoreCipher()

    @Test
    fun `plain values from older installs are read unchanged`() {
        assertEquals("legacy-token", cipher.decrypt("legacy-token"))
    }

    @Test
    fun `corrupted ciphertext never crashes the caller`() {
        assertNull(cipher.decrypt("v1:not-valid-data"))
    }
}
