package com.aistudio.constitutionng.feature.reader

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.aistudio.constitutionng.core.designsystem.R as DesignR
import com.aistudio.constitutionng.core.model.CitationFormatter
import com.aistudio.constitutionng.core.model.ConstitutionSection
import java.io.File
import java.io.FileOutputStream

object CitationImageRenderer {

  fun shareSectionAsImage(
    context: Context,
    section: ConstitutionSection,
    excerptParagraphIndex: Int = 0,
  ) {
    val file = renderCitationPng(context, section, excerptParagraphIndex)
    val authority = "${context.packageName}.fileprovider"
    val uri: Uri = FileProvider.getUriForFile(context, authority, file)
    val citation = CitationFormatter.format(section.sectionNumber, isSchedule = section.isSchedule)
    val shareIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(
          Intent.EXTRA_TEXT,
          "$citation — ${section.title}\n\nShared via Constitution NG (Offline CFRN 1999).",
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(shareIntent, "Share Citation Card"))
  }

  fun renderCitationPng(
    context: Context,
    section: ConstitutionSection,
    excerptParagraphIndex: Int = 0,
  ): File {
    val width = 1080
    val padding = 68f
    val contentWidth = (width - padding * 2).toInt()

    val bodyFont = runCatching {
      ResourcesCompat.getFont(context, DesignR.font.plus_jakarta_sans)
    }.getOrNull() ?: Typeface.DEFAULT
    val serifFont = runCatching {
      ResourcesCompat.getFont(context, DesignR.font.merriweather)
    }.getOrNull() ?: Typeface.SERIF

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#131A16")
      textSize = 46f
      typeface = Typeface.create(serifFont, Typeface.BOLD)
    }
    val quoteRaw =
      section.body.getOrElse(excerptParagraphIndex) { section.body.firstOrNull().orEmpty() }
        .let { if (it.length > 520) it.take(517) + "..." else it }

    val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#24312A")
      textSize = 36f
      typeface = bodyFont
    }

    val titleLayout = StaticLayout.Builder.obtain(
      section.title,
      0,
      section.title.length,
      titlePaint,
      contentWidth,
    ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(6f, 1.0f).build()

    val quoteLayout = StaticLayout.Builder.obtain(
      quoteRaw,
      0,
      quoteRaw.length,
      quotePaint,
      contentWidth,
    ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(10f, 1.15f).build()

    val headerBandHeight = 160f
    val totalHeight = (headerBandHeight + 70f + titleLayout.height + 36f + quoteLayout.height + 150f)
      .toInt()
      .coerceIn(720, 1920)

    val bitmap = Bitmap.createBitmap(width, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Warm civic paper canvas
    canvas.drawColor(Color.parseColor("#F7F8F4"))

    // Emerald header banner
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#006B40") }
    canvas.drawRect(0f, 0f, width.toFloat(), headerBandHeight, headerPaint)

    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6B84C") }
    val badgeRect = RectF(padding, 46f, padding + 320f, 114f)
    canvas.drawRoundRect(badgeRect, 18f, 18f, badgePaint)

    val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#131A16")
      textSize = 30f
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val badgeLabel = if (section.isSchedule) section.sectionNumber else "Section ${section.sectionNumber}"
    canvas.drawText(badgeLabel, padding + 26f, 91f, badgeTextPaint)

    val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 28f
      typeface = Typeface.create(bodyFont, Typeface.BOLD)
    }
    canvas.drawText("CFRN 1999 (AS ALTERED)", padding + 350f, 90f, headerSubPaint)

    // Title + quote
    canvas.save()
    canvas.translate(padding, headerBandHeight + 52f)
    titleLayout.draw(canvas)
    canvas.translate(0f, titleLayout.height + 32f)

    // Accent bar
    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#008751") }
    canvas.drawRoundRect(RectF(0f, 0f, 10f, quoteLayout.height.toFloat()), 5f, 5f, barPaint)
    canvas.translate(28f, 0f)
    quoteLayout.draw(canvas)
    canvas.restore()

    // Footer
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#D8DFD7")
      strokeWidth = 2f
    }
    val footerY = totalHeight - 96f
    canvas.drawLine(padding, footerY, width - padding, footerY, dividerPaint)

    val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#526058")
      textSize = 26f
      typeface = bodyFont
    }
    val citation = CitationFormatter.format(section.sectionNumber, isSchedule = section.isSchedule)
    canvas.drawText(citation, padding, footerY + 46f, footerPaint)
    canvas.drawText("Constitution NG · Offline Civic Utility", padding, footerY + 80f, footerPaint)

    val dir = File(context.cacheDir, "shared_citations").apply { mkdirs() }
    val outFile = File(dir, "cfrn_section_${section.sectionNumber.replace(" ", "_")}.png")
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
    }
    bitmap.recycle()
    return outFile
  }
}
