package com.example.data.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.domain.calculator.WeekCalendarHelper
import com.example.domain.model.DailyCellTone
import com.example.domain.model.RankedMemberPerformance
import com.example.domain.model.WeeklySummaryStats
import com.example.domain.model.WorkDay
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object ReportPngExporter {
  private const val CANVAS_WIDTH = 2200
  private const val MARGIN_X = 56f
  private const val HEADER_HEIGHT = 170f
  private const val TABLE_HEADER_HEIGHT = 74f
  private const val ROW_HEIGHT = 68f
  private const val FOOTER_HEIGHT = 104f

  fun renderReportBitmap(
    periodTitle: String,
    dateRangeLabel: String,
    startDateIso: String,
    endDateIso: String,
    rows: List<RankedMemberPerformance>,
    summary: WeeklySummaryStats,
  ): Bitmap {
    val contentRows = maxOf(rows.size, 1)
    val totalHeight = (HEADER_HEIGHT + TABLE_HEADER_HEIGHT + contentRows * ROW_HEIGHT + FOOTER_HEIGHT + 40f).toInt()
    val bitmap = Bitmap.createBitmap(CANVAS_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.WHITE)

    val tableWidth = CANVAS_WIDTH - (MARGIN_X * 2)
    // 9 columns: POSITION(160), ID NO(250), MON..SAT(6 * 228 = 1368), TOTAL(310) -> sum = 2088 = 2200 - 112
    val colWidths = floatArrayOf(160f, 250f, 228f, 228f, 228f, 228f, 228f, 228f, 310f)
    val headers = listOf("POSITION", "ID NO.", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "TOTAL")

    // Paints
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F2942")
      textSize = 42f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F4C3A")
      textSize = 30f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#475569")
      textSize = 24f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val headerBgPaint = Paint().apply {
      color = Color.parseColor("#0F2942")
      style = Paint.Style.FILL
    }
    val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 24f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val borderPaint = Paint().apply {
      color = Color.parseColor("#CBD5E1")
      style = Paint.Style.STROKE
      strokeWidth = 2f
    }
    val strongBorderPaint = Paint().apply {
      color = Color.parseColor("#64748B")
      style = Paint.Style.STROKE
      strokeWidth = 3f
    }
    val cellFillPaint = Paint().apply { style = Paint.Style.FILL }
    val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = 25f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val idTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      textSize = 25f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val patAccentPaint = Paint().apply {
      color = Color.parseColor("#2563EB")
      style = Paint.Style.FILL
    }

    // Draw top header section
    canvas.drawText("WEEKLY TEAM PERFORMANCE TRACKER", MARGIN_X, 66f, titlePaint)
    canvas.drawText(periodTitle.uppercase(), MARGIN_X, 108f, subTitlePaint)
    val startPretty = WeekCalendarHelper.formatFullDateWithDay(startDateIso)
    val endPretty = WeekCalendarHelper.formatFullDateWithDay(endDateIso)
    canvas.drawText("Period: $dateRangeLabel  ($startPretty  to  $endPretty)", MARGIN_X, 144f, metaPaint)

    // Draw Table Header
    var curY = HEADER_HEIGHT
    var curX = MARGIN_X
    for (i in headers.indices) {
      val w = colWidths[i]
      val rect = RectF(curX, curY, curX + w, curY + TABLE_HEADER_HEIGHT)
      canvas.drawRect(rect, headerBgPaint)
      canvas.drawRect(rect, borderPaint)
      val textY = curY + TABLE_HEADER_HEIGHT / 2f - (headerTextPaint.descent() + headerTextPaint.ascent()) / 2f
      canvas.drawText(headers[i], curX + w / 2f, textY, headerTextPaint)
      curX += w
    }
    curY += TABLE_HEADER_HEIGHT

    // Draw Data Rows
    if (rows.isEmpty()) {
      val emptyRect = RectF(MARGIN_X, curY, MARGIN_X + tableWidth, curY + ROW_HEIGHT)
      cellFillPaint.color = Color.parseColor("#F8FAFC")
      canvas.drawRect(emptyRect, cellFillPaint)
      canvas.drawRect(emptyRect, borderPaint)
      metaPaint.textAlign = Paint.Align.CENTER
      val textY = curY + ROW_HEIGHT / 2f - (metaPaint.descent() + metaPaint.ascent()) / 2f
      canvas.drawText("No team members in this report", MARGIN_X + tableWidth / 2f, textY, metaPaint)
      metaPaint.textAlign = Paint.Align.LEFT
      curY += ROW_HEIGHT
    } else {
      rows.forEachIndexed { rowIdx, row ->
        curX = MARGIN_X
        val baseRowBg = when {
          row.isPrimaryUser -> Color.parseColor("#EFF6FF")
          rowIdx % 2 == 1 -> Color.parseColor("#F8FAFC")
          else -> Color.WHITE
        }

        // 1. POSITION
        drawCell(
          canvas = canvas,
          x = curX,
          y = curY,
          width = colWidths[0],
          height = ROW_HEIGHT,
          bgColor = baseRowBg,
          textColor = if (row.rank == 1) Color.parseColor("#92400E") else Color.parseColor("#0F172A"),
          text = row.formattedPosition,
          fillPaint = cellFillPaint,
          borderPaint = borderPaint,
          textPaint = idTextPaint,
        )
        if (row.isPrimaryUser) {
          canvas.drawRect(RectF(curX, curY, curX + 8f, curY + ROW_HEIGHT), patAccentPaint)
        }
        curX += colWidths[0]

        // 2. ID NO.
        val idLabel = if (row.isPrimaryUser) "${row.memberCode} (YOU)" else row.memberCode
        drawCell(
          canvas = canvas,
          x = curX,
          y = curY,
          width = colWidths[1],
          height = ROW_HEIGHT,
          bgColor = baseRowBg,
          textColor = if (row.isPrimaryUser) Color.parseColor("#1E3A8A") else Color.parseColor("#0F172A"),
          text = idLabel,
          fillPaint = cellFillPaint,
          borderPaint = borderPaint,
          textPaint = idTextPaint,
        )
        curX += colWidths[1]

        // 3..8 MONDAY..SATURDAY
        WorkDay.entries.forEachIndexed { dayOffset, day ->
          val cell = row.cells[day]
          val (bg, fg) = toneToColors(cell?.tone ?: DailyCellTone.BLANK, baseRowBg)
          drawCell(
            canvas = canvas,
            x = curX,
            y = curY,
            width = colWidths[2 + dayOffset],
            height = ROW_HEIGHT,
            bgColor = bg,
            textColor = fg,
            text = cell?.formattedValue.orEmpty(),
            fillPaint = cellFillPaint,
            borderPaint = borderPaint,
            textPaint = cellTextPaint,
          )
          curX += colWidths[2 + dayOffset]
        }

        // 9. TOTAL / AVERAGE
        val totalBg = if (row.isPrimaryUser) Color.parseColor("#DBEAFE") else Color.parseColor("#F1F5F9")
        drawCell(
          canvas = canvas,
          x = curX,
          y = curY,
          width = colWidths[8],
          height = ROW_HEIGHT,
          bgColor = totalBg,
          textColor = Color.parseColor("#0F172A"),
          text = row.formattedAverage,
          fillPaint = cellFillPaint,
          borderPaint = borderPaint,
          textPaint = cellTextPaint,
        )
        curY += ROW_HEIGHT
      }
    }

    // Outer table border
    canvas.drawRect(
      RectF(MARGIN_X, HEADER_HEIGHT, MARGIN_X + tableWidth, curY),
      strongBorderPaint,
    )

    // Summary Footer
    val footerY = curY + 46f
    val leaderStr = summary.currentLeaderId?.let { "$it (${summary.formattedHighestAverage})" } ?: "No entries yet"
    val footerLine1 = "Leader: $leaderStr   |   Team Average: ${summary.formattedTeamAverage}   |   Days Recorded: ${summary.recordedDaysCount}/6   |   PAT1960: ${summary.primaryUserPosition} (${summary.primaryUserAverage})"
    canvas.drawText(footerLine1, MARGIN_X, footerY, metaPaint)

    return bitmap
  }

  private fun drawCell(
    canvas: Canvas,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    bgColor: Int,
    textColor: Int,
    text: String,
    fillPaint: Paint,
    borderPaint: Paint,
    textPaint: Paint,
  ) {
    val rect = RectF(x, y, x + width, y + height)
    fillPaint.color = bgColor
    canvas.drawRect(rect, fillPaint)
    canvas.drawRect(rect, borderPaint)
    if (text.isNotEmpty()) {
      textPaint.color = textColor
      val textY = y + height / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
      canvas.drawText(text, x + width / 2f, textY, textPaint)
    }
  }

  private fun toneToColors(tone: DailyCellTone, blankFallbackBg: Int): Pair<Int, Int> {
    return when (tone) {
      DailyCellTone.DARK_GREEN -> Color.parseColor("#1B5E20") to Color.WHITE
      DailyCellTone.LIGHT_GREEN -> Color.parseColor("#C8E6C9") to Color.parseColor("#14532D")
      DailyCellTone.LIGHT_RED -> Color.parseColor("#FFCDD2") to Color.parseColor("#7F1D1D")
      DailyCellTone.STRONG_RED -> Color.parseColor("#C62828") to Color.WHITE
      DailyCellTone.NEUTRAL -> Color.WHITE to Color.parseColor("#0F172A")
      DailyCellTone.BLANK -> blankFallbackBg to Color.parseColor("#64748B")
    }
  }

  fun writeBitmapToStream(bitmap: Bitmap, outputStream: OutputStream) {
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
    outputStream.flush()
  }

  fun savePngToMediaStoreOrAppStorage(
    context: Context,
    fileName: String,
    bitmap: Bitmap,
  ): Result<Pair<Uri, String>> {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
          put(MediaStore.Images.Media.MIME_TYPE, "image/png")
          put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TeamTracker")
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
          ?: error("Could not create MediaStore image entry")
        resolver.openOutputStream(uri)?.use { stream ->
          writeBitmapToStream(bitmap, stream)
        } ?: error("Could not open output stream")
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        uri to "Pictures/TeamTracker/$fileName"
      } else {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { stream ->
          writeBitmapToStream(bitmap, stream)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        uri to file.absolutePath
      }
    }
  }

  fun savePngToShareCache(
    context: Context,
    fileName: String,
    bitmap: Bitmap,
  ): Result<Uri> {
    return runCatching {
      val dir = File(context.cacheDir, "reports").apply { mkdirs() }
      val file = File(dir, fileName)
      FileOutputStream(file).use { stream ->
        writeBitmapToStream(bitmap, stream)
      }
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
  }
}
