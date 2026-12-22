package dev.sidewall.app.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.FileProvider
import dev.sidewall.core.BikePhotoKind
import dev.sidewall.core.GarageNaming
import dev.sidewall.core.TrainingSampleSidecar
import dev.sidewall.core.ValveType
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Packages a privacy-safe training sample archive (`sample.jpg` + `label.json`) inside
 * `cacheDir/exports/` for sharing via Android's native Share Sheet with zero INTERNET permission.
 */
object TrainingSampleExporter {

    private const val MAX_EXPORT_EDGE_PX = 1600

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    fun writeSampleArchive(
        exportDir: File,
        jpegBytes: ByteArray,
        sidecar: TrainingSampleSidecar
    ): File {
        require(JpegExifStripper.isJpeg(jpegBytes)) { "Sample export only accepts JPEG data" }
        exportDir.mkdirs()
        pruneOldExports(exportDir)

        // Always strip EXIF/GPS/XMP/COM JPEG segments as defense-in-depth before archiving
        val strippedBytes = JpegExifStripper.stripMetadata(jpegBytes)

        val slug = GarageNaming.sanitizeFileComponent(
            sidecar.etrtoCode ?: sidecar.bsdMm?.toString() ?: sidecar.photoKind.name,
            fallback = "sample"
        )
        val zipFile = File(exportDir, "sidewall_${sidecar.photoKind.name.lowercase()}_${slug}_${sidecar.exportedAtEpochMs}.zip")
        val sidecarJson = json.encodeToString(TrainingSampleSidecar.serializer(), sidecar).toByteArray(Charsets.UTF_8)

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            zos.putNextEntry(ZipEntry("sample.jpg"))
            zos.write(strippedBytes)
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("label.json"))
            zos.write(sidecarJson)
            zos.closeEntry()
        }
        return zipFile
    }

    /**
     * Performs a bounded two-pass decode (preventing OOM on large images) and re-encodes through
     * [Bitmap.compress] + [JpegExifStripper.stripMetadata], guaranteeing EXIF/GPS removal.
     */
    fun reencodeWithoutExif(rawImageFile: File): ByteArray? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(rawImageFile.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_EXPORT_EDGE_PX)
        }
        val bitmap = BitmapFactory.decodeFile(rawImageFile.absolutePath, decodeOpts) ?: return null
        return try {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            JpegExifStripper.stripMetadata(out.toByteArray())
        } finally {
            bitmap.recycle()
        }
    }

    fun buildShareIntent(
        context: Context,
        rawImageFile: File,
        photoKind: BikePhotoKind,
        etrtoCode: String?,
        bsdMm: Int?,
        widthConfirmed: Boolean,
        rawText: String,
        valveType: ValveType,
        includeBikeLabel: String? = null
    ): Intent? {
        val cleanBytes = reencodeWithoutExif(rawImageFile) ?: return null
        val sidecar = TrainingSampleSidecar(
            photoKind = photoKind,
            etrtoCode = etrtoCode,
            bsdMm = bsdMm,
            widthConfirmed = widthConfirmed,
            rawText = rawText,
            valveType = valveType,
            exportedAtEpochMs = System.currentTimeMillis(),
            bikeLabel = includeBikeLabel?.takeIf { it.isNotBlank() }
        )
        val exportDir = File(context.cacheDir, "exports")
        val zipFile = writeSampleArchive(exportDir, cleanBytes, sidecar)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)

        return Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Sidewall labeled sample (${etrtoCode ?: bsdMm ?: photoKind.displayName})")
            clipData = ClipData.newRawUri("Sidewall sample archive", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    internal fun computeInSampleSize(width: Int, height: Int, maxEdgePx: Int): Int {
        var sample = 1
        var longest = maxOf(width, height)
        while (longest / 2 >= maxEdgePx) {
            sample *= 2
            longest /= 2
        }
        return sample
    }

    internal fun pruneOldExports(exportDir: File, maxFiles: Int = 10) {
        val existing = exportDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        existing.drop(maxFiles).forEach { it.delete() }
    }
}
