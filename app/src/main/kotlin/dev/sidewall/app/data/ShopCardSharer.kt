package dev.sidewall.app.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withTranslation
import dev.sidewall.core.GarageNaming
import dev.sidewall.core.MechanicCardFormatter
import dev.sidewall.core.MechanicCardModel
import dev.sidewall.core.WarningSeverity
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a high-contrast, offline Shop Card PNG into `cacheDir/exports/` and packages it with
 * copyable shop/buying text in an Android `ACTION_SEND` Share Sheet intent.
 */
object ShopCardSharer {

    private const val CARD_WIDTH_PX = 1080
    private const val OUTER_PAD = 56f
    private const val INNER_PAD = 40f

    fun renderCardBitmap(card: MechanicCardModel): Bitmap {
        val contentWidth = (CARD_WIDTH_PX - OUTER_PAD * 2 - INNER_PAD * 2).toInt()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#475569".toColorInt()
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val heroPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#0F172A".toColorInt()
            textSize = 86f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val secondaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#334155".toColorInt()
            textSize = 38f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#0F766E".toColorInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#0F172A".toColorInt()
            textSize = 40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#1E293B".toColorInt()
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val warnTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#991B1B".toColorInt()
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val warnBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#7F1D1D".toColorInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val infoTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#1E3A8A".toColorInt()
            textSize = 34f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val infoBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#1E40AF".toColorInt()
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#64748B".toColorInt()
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val titleLayout = buildLayout(card.title, titlePaint, contentWidth, maxLines = 3)
        val heroLayout = buildLayout(card.primaryHeadline, heroPaint, contentWidth)
        val secondaryLayout = buildLayout(card.secondaryLabel, secondaryPaint, contentWidth)
        val pressureLayout = card.pressureLabel?.takeIf { it.isNotBlank() }?.let {
            buildLayout("Pressure: $it", bodyPaint, contentWidth)
        }
        val guide = card.tubeBuyingGuide
        val askLayout = guide?.askForLine?.takeIf { it.isNotBlank() }?.let {
            buildLayout("Ask for: $it", bodyBoldPaint, contentWidth)
        }
        val tubeLayouts = if (guide != null && guide.options.isNotEmpty()) {
            guide.options.take(3).map { opt ->
                buildLayout("• ${opt.primaryBoxLabel} (${opt.fitBadge} · ETRTO ${opt.etrtoRange})", bodyPaint, contentWidth)
            }
        } else {
            card.tubeBoxLabels.take(3).map { label ->
                buildLayout("• $label", bodyBoldPaint, contentWidth)
            }
        }
        val anyBoxLayout = guide?.anyBoxRule?.takeIf { it.isNotBlank() }?.let {
            buildLayout(it, secondaryPaint, contentWidth)
        }
        val valveText = if (guide != null) {
            "Valve: ${card.valveLabel} — ${guide.valveStemGuidance}"
        } else {
            "Valve: ${card.valveLabel}"
        }
        val valveLayout = buildLayout(valveText, bodyPaint, contentWidth)
        val rimAndFrameText = listOfNotNull(
            card.rimSummary?.takeIf { it.isNotBlank() },
            card.frameClearanceSummary?.takeIf { it.isNotBlank() }
        ).joinToString("\n").ifBlank { null }
        val rimAndFrameLayout = rimAndFrameText?.let { buildLayout(it, bodyPaint, contentWidth) }
        val warningLayouts = card.warnings.take(2).map { w ->
            val isCaution = w.severity == WarningSeverity.CAUTION
            val tPaint = if (isCaution) warnTitlePaint else infoTitlePaint
            val bPaint = if (isCaution) warnBodyPaint else infoBodyPaint
            Triple(
                isCaution,
                buildLayout(w.title, tPaint, contentWidth - 32),
                buildLayout(w.detail, bPaint, contentWidth - 32)
            )
        }

        // Measure dynamic total height (matching drawing offsets exactly) and cap at 4096px
        var cursorY = OUTER_PAD + INNER_PAD
        cursorY += 56f + 20f // badge row + gap
        cursorY += titleLayout.height + 12f
        cursorY += heroLayout.height + 14f
        cursorY += secondaryLayout.height
        if (pressureLayout != null) cursorY += 20f + pressureLayout.height

        if (warningLayouts.isNotEmpty()) {
            cursorY += 24f
            warningLayouts.forEach { (_, wt, wb) ->
                cursorY += wt.height + wb.height + 48f
            }
        }

        cursorY += 48f // divider 1 (24 + 24)
        cursorY += 44f // TUBE TO BUY header
        if (askLayout != null) cursorY += askLayout.height + 12f
        tubeLayouts.forEach { cursorY += it.height + 10f }
        if (anyBoxLayout != null) cursorY += anyBoxLayout.height + 10f
        cursorY += 6f + valveLayout.height
        if (rimAndFrameLayout != null) {
            cursorY += 48f // divider 2 (24 + 24)
            cursorY += 44f // WHEEL RIM & FRAME header
            cursorY += rimAndFrameLayout.height + 24f
        } else {
            cursorY += 24f
        }

        cursorY += 56f // footer clearance
        val totalHeight = (cursorY + INNER_PAD + OUTER_PAD).toInt().coerceIn(860, 4096)

        val bitmap = createBitmap(CARD_WIDTH_PX, totalHeight)
        val canvas = Canvas(bitmap)

        // Outer backdrop
        canvas.drawColor("#F1F5F9".toColorInt())

        // Crisp white rounded card
        val cardRect = RectF(
            OUTER_PAD,
            OUTER_PAD,
            CARD_WIDTH_PX - OUTER_PAD,
            totalHeight - OUTER_PAD
        )
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#CBD5E1".toColorInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, cardBgPaint)
        canvas.drawRoundRect(cardRect, 36f, 36f, cardBorderPaint)

        val left = OUTER_PAD + INNER_PAD
        val right = CARD_WIDTH_PX - OUTER_PAD - INNER_PAD
        var y = OUTER_PAD + INNER_PAD

        // Top badge pill: SIDEWALL SHOP CARD + status
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#E0F2FE".toColorInt()
        }
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#0369A1".toColorInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val badgeText = "SIDEWALL · SHOP CARD"
        val badgeW = pillTextPaint.measureText(badgeText) + 40f
        canvas.drawRoundRect(RectF(left, y, left + badgeW, y + 48f), 24f, 24f, pillPaint)
        canvas.drawText(badgeText, left + 20f, y + 33f, pillTextPaint)

        val statusText = if (card.widthConfirmed) "CONFIRMED" else "CHECK WIDTH"
        val statusBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (card.widthConfirmed) "#DCFCE7".toColorInt() else "#FEF3C7".toColorInt()
        }
        val statusInk = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (card.widthConfirmed) "#166534".toColorInt() else "#92400E".toColorInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val statusW = statusInk.measureText(statusText) + 40f
        canvas.drawRoundRect(RectF(right - statusW, y, right, y + 48f), 24f, 24f, statusBg)
        canvas.drawText(statusText, right - statusW + 20f, y + 33f, statusInk)
        y += 56f + 20f

        drawLayout(canvas, titleLayout, left, y)
        y += titleLayout.height + 12f

        drawLayout(canvas, heroLayout, left, y)
        y += heroLayout.height + 14f

        drawLayout(canvas, secondaryLayout, left, y)
        y += secondaryLayout.height

        if (pressureLayout != null) {
            y += 20f
            drawLayout(canvas, pressureLayout, left, y)
            y += pressureLayout.height
        }

        // Warnings right below hero so sizing-trap alerts are never missed at the shop counter
        if (warningLayouts.isNotEmpty()) {
            y += 24f
            warningLayouts.forEach { (isCaution, wt, wb) ->
                val boxH = wt.height + wb.height + 32f
                val warnBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isCaution) "#FEF2F2".toColorInt() else "#EFF6FF".toColorInt()
                }
                canvas.drawRoundRect(RectF(left, y, right, y + boxH), 20f, 20f, warnBg)
                drawLayout(canvas, wt, left + 16f, y + 14f)
                drawLayout(canvas, wb, left + 16f, y + 18f + wt.height)
                y += boxH + 16f
            }
        }

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#E2E8F0".toColorInt()
            strokeWidth = 2f
        }
        y += 24f
        canvas.drawLine(left, y, right, y, dividerPaint)
        y += 24f

        canvas.drawText("TUBE TO BUY", left, y + 26f, sectionHeaderPaint)
        y += 44f
        if (askLayout != null) {
            drawLayout(canvas, askLayout, left, y)
            y += askLayout.height + 12f
        }
        tubeLayouts.forEach { layout ->
            drawLayout(canvas, layout, left, y)
            y += layout.height + 10f
        }
        if (anyBoxLayout != null) {
            drawLayout(canvas, anyBoxLayout, left, y)
            y += anyBoxLayout.height + 10f
        }
        y += 6f
        drawLayout(canvas, valveLayout, left, y)
        y += valveLayout.height + 24f

        if (rimAndFrameLayout != null) {
            canvas.drawLine(left, y, right, y, dividerPaint)
            y += 24f

            val sectionTitle = when {
                card.rimSummary != null && card.frameClearanceSummary != null -> "WHEEL RIM & FRAME"
                card.rimSummary != null -> "WHEEL RIM"
                else -> "FRAME CLEARANCE"
            }
            canvas.drawText(sectionTitle, left, y + 26f, sectionHeaderPaint)
            y += 44f
            drawLayout(canvas, rimAndFrameLayout, left, y)
        }

        canvas.drawText("Generated offline by Sidewall", left, totalHeight - OUTER_PAD - 24f, footerPaint)
        return bitmap
    }

    fun writeCardPng(
        exportDir: File,
        card: MechanicCardModel,
        nowEpochMs: Long = System.currentTimeMillis()
    ): File {
        exportDir.mkdirs()
        TrainingSampleExporter.pruneOldExports(exportDir)
        val slug = GarageNaming.sanitizeFileComponent(
            "${card.title}_${card.primaryHeadline}",
            fallback = "shop_card"
        )
        val pngFile = File(exportDir, "sidewall_card_${slug}_${nowEpochMs}.png")
        val tmpFile = File(exportDir, "${pngFile.name}.tmp")
        val bitmap = renderCardBitmap(card)
        try {
            FileOutputStream(tmpFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            if (!tmpFile.renameTo(pngFile)) {
                tmpFile.copyTo(pngFile, overwrite = true)
                tmpFile.delete()
            }
        } finally {
            bitmap.recycle()
            if (tmpFile.exists()) tmpFile.delete()
        }
        return pngFile
    }

    fun buildShareIntent(
        context: Context,
        card: MechanicCardModel,
        shoppingUrl: String?
    ): Intent {
        val exportDir = File(context.cacheDir, "exports")
        val pngFile = writeCardPng(exportDir, card)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pngFile)
        val shareText = MechanicCardFormatter.buildShareText(card, shoppingUrl)

        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${card.title} — ${card.primaryHeadline}")
            putExtra(Intent.EXTRA_TEXT, shareText)
            clipData = ClipData.newRawUri("Sidewall shop card", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        maxLines: Int = Int.MAX_VALUE
    ): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.0f)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .build()

    private fun drawLayout(canvas: Canvas, layout: StaticLayout, x: Float, y: Float) {
        canvas.withTranslation(x, y) {
            layout.draw(this)
        }
    }
}
