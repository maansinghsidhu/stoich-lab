package com.northfield.stoichlab.data.ai

import android.content.Context
import android.graphics.Bitmap
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.northfield.stoichlab.domain.BalanceResult
import com.northfield.stoichlab.domain.ChemicalFormulaParser
import com.northfield.stoichlab.domain.FormulaParseResult
import com.northfield.stoichlab.domain.ReactionBalancer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class StoichAiExtraction(
    val formula: String = "",
    val equation: String = "",
    val reactantMasses: Map<String, Double> = emptyMap(),
    val actualYieldG: Double? = null,
    val errorAnalysis: String = "",
    val source: String = "Offline Deterministic Parser",
)

class StoichAiAnalyzer(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun analyze(promptText: String, bitmap: Bitmap?): StoichAiExtraction =
        withContext(Dispatchers.IO) {
            val firebaseReady = runCatching {
                FirebaseApp.getApps(context).isNotEmpty()
            }.getOrDefault(false)
            if (firebaseReady) {
                val live = runCatching { invokeGemini(promptText, bitmap) }.getOrNull()
                if (live != null && (live.equation.isNotBlank() || live.formula.isNotBlank())) {
                    return@withContext live
                }
            }
            deterministicFallback(promptText, hasImage = bitmap != null)
        }

    private suspend fun invokeGemini(promptText: String, bitmap: Bitmap?): StoichAiExtraction? {
        val model = Firebase.ai.generativeModel(modelName = "gemini-2.5-flash")

        val instruction = buildString {
            appendLine("You are an analytical chemistry stoichiometry assistant.")
            appendLine("Extract chemical formula, equation (using '->'), reactantMasses in g,")
            appendLine("optional actualYieldG, and concise errorAnalysis as strict JSON:")
            appendLine(
                """{"formula":"...","equation":"A + B -> C",""" +
                    """"reactantMasses":{"A":10.0},"actualYieldG":null,"errorAnalysis":"..."}""",
            )
            if (promptText.isNotBlank()) {
                appendLine("Lab notes: $promptText")
            }
        }

        val response = model.generateContent(
            content {
                if (bitmap != null) {
                    image(bitmap)
                }
                text(instruction)
            },
        )
        val raw = response.text?.trim().orEmpty()
        val jsonSlice = extractJsonObject(raw) ?: return null
        val parsed = json.decodeFromString<StoichAiExtraction>(jsonSlice)
        return parsed.copy(source = "Gemini 2.5 Flash (Firebase AI Logic)")
    }

    fun deterministicFallback(promptText: String, hasImage: Boolean = false): StoichAiExtraction {
        val trimmed = promptText.trim()
        if (trimmed.isEmpty()) {
            val msg = if (hasImage) {
                "Preview mode extracted sample lab photo data. Connect Firebase AI for live OCR."
            } else {
                "Loaded classic iron oxidation benchmark for offline verification."
            }
            return StoichAiExtraction(
                formula = "CuSO4·5H2O",
                equation = "Fe + O2 -> Fe2O3",
                reactantMasses = mapOf("Fe" to 15.0, "O2" to 8.0),
                errorAnalysis = msg,
                source = "Offline Deterministic Preview",
            )
        }

        val term = "(?:\\d+)?[A-Z][A-Za-z0-9()\\[\\]·.*]*"
        val side = "$term(?:\\s*\\+\\s*$term)*"
        val eqRegex = Regex("($side\\s*(?:->|→|=>|=)\\s*$side)")
        val eqMatch = eqRegex.find(trimmed)?.value?.trim().orEmpty()
        val normalizedEq = eqMatch.replace("→", "->").replace("=>", "->").replace("=", "->")

        val masses = linkedMapOf<String, Double>()
        val massPairRegex = Regex("(\\d+(?:\\.\\d+)?)\\s*g\\s+(?:of\\s+)?([A-Z][A-Za-z0-9()·.*]+)")
        massPairRegex.findAll(trimmed).forEach { match ->
            val mass = match.groupValues[1].toDoubleOrNull()
            val formula = match.groupValues[2].trimEnd('.', ',', ';')
            if (mass != null && ChemicalFormulaParser.parse(formula) is FormulaParseResult.Success) {
                masses[formula] = mass
            }
        }

        val extractedFormula = masses.keys.firstOrNull()
            ?: Regex("\\b([A-Z][A-Za-z0-9()·*]{1,24})\\b")
                .findAll(trimmed)
                .map { it.groupValues[1] }
                .firstOrNull { ChemicalFormulaParser.parse(it) is FormulaParseResult.Success }
            ?: "H2O"

        val balanced = if (normalizedEq.isNotBlank()) ReactionBalancer.balance(normalizedEq) else null
        val analysis = when (balanced) {
            is BalanceResult.Success ->
                "Balanced as ${balanced.formattedEquation}. Check anhydrous vs hydrate mass."
            else ->
                "Parsed $extractedFormula offline. Enter reaction with '->' for limiting-reagent steps."
        }

        return StoichAiExtraction(
            formula = extractedFormula,
            equation = normalizedEq,
            reactantMasses = masses,
            errorAnalysis = analysis,
            source = "Offline Deterministic Parser",
        )
    }

    private fun extractJsonObject(text: String): String? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else null
    }
}
