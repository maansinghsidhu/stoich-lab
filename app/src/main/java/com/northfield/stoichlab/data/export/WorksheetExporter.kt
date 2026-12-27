package com.northfield.stoichlab.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.northfield.stoichlab.data.local.LabWorkbookEntity
import com.northfield.stoichlab.data.local.SavedTitrationEntity
import com.northfield.stoichlab.domain.LimitingReagentResult
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale

@Serializable
data class StoichLabBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val workbooks: List<LabWorkbookEntity> = emptyList(),
    val titrations: List<SavedTitrationEntity> = emptyList(),
)

object WorksheetExporter {
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    const val MAX_IMPORT_RECORDS = 500

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val dangerousFormulaPrefixes = charArrayOf('=', '+', '-', '@', '\t', '\r')

    fun escapeCsvCell(raw: String): String {
        val neutralized = if (raw.isNotEmpty() && raw[0] in dangerousFormulaPrefixes) {
            "'$raw"
        } else {
            raw
        }
        val escaped = neutralized.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun buildWorkbooksCsv(
        workbooks: List<LabWorkbookEntity>,
        titrations: List<SavedTitrationEntity>,
    ): String {
        val sb = StringBuilder()
        sb.appendLine(
            "Section,ID,Title,FormulaOrSystem,MolarMassOrAnalyteM," +
                "EquationOrIndicator,LimitingOrEqVolMl,YieldOrEqPh,Notes",
        )
        workbooks.forEach { w ->
            val row = listOf(
                "WORKBOOK",
                w.id,
                w.title,
                w.formula,
                String.format(Locale.US, "%.4f", w.molarMassGPerMol),
                w.equation,
                w.limitingReagent,
                String.format(Locale.US, "%.3f", w.theoreticalYieldG),
                w.notes,
            ).joinToString(",") { escapeCsvCell(it) }
            sb.appendLine(row)
        }
        titrations.forEach { t ->
            val row = listOf(
                "TITRATION",
                t.id,
                t.title,
                t.systemName,
                String.format(Locale.US, "%.3f", t.analyteMolarity),
                t.indicator,
                String.format(Locale.US, "%.2f", t.eqVolumeMl),
                String.format(Locale.US, "%.2f", t.eqPh),
                "pKa=${String.format(Locale.US, "%.2f", t.pka)}",
            ).joinToString(",") { escapeCsvCell(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun buildLimitingWorksheetCsv(result: LimitingReagentResult): String {
        val sb = StringBuilder()
        sb.appendLine("StoichLab Dimensional Analysis Worksheet")
        sb.appendLine("Equation,${escapeCsvCell(result.balanced.formattedEquation)}")
        sb.appendLine("Limiting Reagent,${escapeCsvCell(result.limitingReactants.joinToString(", "))}")
        sb.appendLine("Reactant,Coefficient,MolarMass(g/mol),InputMass(g),InputMoles,Limiting,Excess(g)")
        result.reactantSummaries.forEach { r ->
            sb.appendLine(
                listOf(
                    r.formula,
                    r.coefficient.toString(),
                    String.format(Locale.US, "%.3f", r.molarMass),
                    String.format(Locale.US, "%.3f", r.inputMassG),
                    String.format(Locale.US, "%.4f", r.inputMoles),
                    r.isLimiting.toString(),
                    String.format(Locale.US, "%.3f", r.excessRemainingG),
                ).joinToString(",") { escapeCsvCell(it) },
            )
        }
        sb.appendLine("Step,Detail")
        result.steps.forEach { step ->
            sb.appendLine("${escapeCsvCell(step.title)},${escapeCsvCell(step.equationLine)}")
        }
        return sb.toString()
    }

    fun buildBackupJson(
        workbooks: List<LabWorkbookEntity>,
        titrations: List<SavedTitrationEntity>,
    ): String = json.encodeToString(
        StoichLabBackupPayload(
            exportedAtMillis = System.currentTimeMillis(),
            workbooks = workbooks,
            titrations = titrations,
        ),
    )

    fun parseBackupJson(rawText: String): StoichLabBackupPayload? {
        if (rawText.length > MAX_IMPORT_BYTES) return null
        return runCatching {
            val payload = json.decodeFromString<StoichLabBackupPayload>(rawText)
            if (payload.workbooks.size + payload.titrations.size > MAX_IMPORT_RECORDS) {
                return null
            }
            payload
        }.getOrNull()
    }

    fun readBoundedStreamText(inputStream: InputStream): String? {
        val bytes = inputStream.readBytes()
        if (bytes.size > MAX_IMPORT_BYTES) return null
        return bytes.toString(Charsets.UTF_8)
    }

    fun writeTextShareFile(context: Context, fileName: String, content: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val target = File(dir, fileName)
        target.writeText(content, Charsets.UTF_8)
        return target
    }

    fun generatePreLabPdfReport(
        context: Context,
        workbooks: List<LabWorkbookEntity>,
        titrations: List<SavedTitrationEntity>,
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "stoichlab_prelab_report.pdf")
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(0, 114, 102)
            textSize = 20f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.rgb(15, 29, 38)
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(45, 62, 74)
            textSize = 10.5f
        }

        var y = 52f
        canvas.drawText("StoichLab — Branded Pre-Lab Stoichiometry Report", 40f, y, titlePaint)
        y += 22f
        canvas.drawText("Northfield Software LTD · Precision Scientific Glassware", 40f, y, bodyPaint)
        y += 28f

        canvas.drawText("Saved Stoichiometry Workbooks (${workbooks.size})", 40f, y, headerPaint)
        y += 18f
        workbooks.take(10).forEach { w ->
            if (y > 760f) return@forEach
            val line = "${w.title} | ${w.formula} (${String.format(Locale.US, "%.2f", w.molarMassGPerMol)} g/mol) | " +
                "Limiting: ${w.limitingReagent}"
            canvas.drawText(line.take(92), 44f, y, bodyPaint)
            y += 15f
            if (w.equation.isNotBlank()) {
                canvas.drawText("  Eq: ${w.equation}".take(90), 44f, y, bodyPaint)
                y += 15f
            }
        }

        y += 16f
        if (y < 740f) {
            canvas.drawText("Saved Titration Curves (${titrations.size})", 40f, y, headerPaint)
            y += 18f
            titrations.take(8).forEach { t ->
                if (y > 790f) return@forEach
                val line = "${t.title} | ${t.systemName} | Veq=${String.format(Locale.US, "%.2f", t.eqVolumeMl)} mL " +
                    "@ pH ${String.format(Locale.US, "%.2f", t.eqPh)} | ${t.indicator}"
                canvas.drawText(line.take(92), 44f, y, bodyPaint)
                y += 15f
            }
        }

        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
        return file
    }
}
