package dev.sidewall.app.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ModelImportPolicyTest {

    private val oneGb = 1L shl 30

    @Test
    fun `accepts a plausible model with room to spare`() {
        assertNull(ModelImportPolicy.rejectionReason(sizeBytes = oneGb, freeBytes = 3 * oneGb))
    }

    @Test
    fun `rejects an empty or tiny file`() {
        assertNotNull(ModelImportPolicy.rejectionReason(sizeBytes = 0, freeBytes = 3 * oneGb))
        assertNotNull(ModelImportPolicy.rejectionReason(sizeBytes = 1024, freeBytes = 3 * oneGb))
    }

    @Test
    fun `rejects a file that is too large`() {
        assertNotNull(ModelImportPolicy.rejectionReason(sizeBytes = 5 * oneGb, freeBytes = 50 * oneGb))
    }

    @Test
    fun `rejects when there is not enough free space with headroom`() {
        assertNotNull(ModelImportPolicy.rejectionReason(sizeBytes = oneGb, freeBytes = oneGb))
    }

    @Test
    fun `unknown declared size is allowed but still bounded while copying`() {
        assertNull(ModelImportPolicy.rejectionReason(sizeBytes = null, freeBytes = 3 * oneGb))
        val out = ByteArrayOutputStream()
        assertEquals(10L, ModelImportPolicy.copyBounded(ByteArrayInputStream(ByteArray(10)), out, maxBytes = 10))
        assertFailsWith<IllegalStateException> {
            ModelImportPolicy.copyBounded(ByteArrayInputStream(ByteArray(11)), ByteArrayOutputStream(), maxBytes = 10)
        }
    }
}
