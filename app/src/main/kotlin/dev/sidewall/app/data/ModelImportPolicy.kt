package dev.sidewall.app.data

import dev.sidewall.core.ModelImportRules
import java.io.InputStream
import java.io.OutputStream

/** Size and free-space guardrails for a user-picked on-device model file. */
object ModelImportPolicy {
    const val MIN_BYTES: Long = ModelImportRules.MIN_BYTES
    const val MAX_BYTES: Long = ModelImportRules.MAX_BYTES

    /** A plain-English reason to refuse the import, or null if it looks fine. [sizeBytes] null = unknown. */
    fun rejectionReason(sizeBytes: Long?, freeBytes: Long): String? =
        ModelImportRules.rejectionReason(sizeBytes, freeBytes)

    /** Copies at most [maxBytes]; throws instead of silently filling storage. */
    fun copyBounded(input: InputStream, output: OutputStream, maxBytes: Long = MAX_BYTES): Long {
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            check(total <= maxBytes) { "Model file is larger than ${maxBytes / (1L shl 20)} MB" }
            output.write(buffer, 0, read)
        }
        return total
    }
}
