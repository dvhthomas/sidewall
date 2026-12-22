package dev.sidewall.app.data

import java.io.InputStream
import java.io.OutputStream

/** Size and free-space guardrails for a user-picked on-device model file. */
object ModelImportPolicy {
    const val MIN_BYTES: Long = 1L shl 20
    const val MAX_BYTES: Long = 4L shl 30
    private const val FREE_SPACE_HEADROOM_BYTES: Long = 256L shl 20

    /** A plain-English reason to refuse the import, or null if it looks fine. [sizeBytes] null = unknown. */
    fun rejectionReason(sizeBytes: Long?, freeBytes: Long): String? {
        if (sizeBytes != null) {
            if (sizeBytes < MIN_BYTES) return "That file is too small to be a model."
            if (sizeBytes > MAX_BYTES) return "That file is larger than 4 GB, which is too big for this phone."
            if (freeBytes < sizeBytes + FREE_SPACE_HEADROOM_BYTES) return "Not enough free space on this phone for that model."
        }
        return null
    }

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
