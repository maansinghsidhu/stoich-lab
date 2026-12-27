package com.northfield.stoichlab.domain

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow

enum class TitrationSystem(
    val defaultAnalyteName: String,
    val defaultTitrantName: String,
    val defaultPka1: Double,
    val defaultPka2: Double? = null,
) {
    STRONG_ACID_STRONG_BASE("HCl", "NaOH", -6.3),
    WEAK_ACID_STRONG_BASE("CH3COOH", "NaOH", 4.76),
    WEAK_BASE_STRONG_ACID("NH3", "HCl", 9.25),
    DIPROTIC_ACID_STRONG_BASE("H2C2O4", "NaOH", 1.25, 4.27),
}

data class TitrationPoint(
    val volumeMl: Double,
    val ph: Double,
)

data class TitrationCurveResult(
    val system: TitrationSystem,
    val points: List<TitrationPoint>,
    val equivalenceVolumeMl: Double,
    val equivalencePh: Double,
    val secondEquivalenceVolumeMl: Double?,
    val secondEquivalencePh: Double?,
    val halfEquivalencePh: Double?,
    val maxVolumeMl: Double,
    val recommendedIndicator: String,
    val diproticOverlayPoints: List<TitrationPoint>,
) {
    fun interpolatePhAt(volumeMl: Double): Double {
        if (points.isEmpty()) return 7.0
        val clamped = volumeMl.coerceIn(points.first().volumeMl, points.last().volumeMl)
        for (i in 0 until points.lastIndex) {
            val a = points[i]
            val b = points[i + 1]
            if (clamped >= a.volumeMl && clamped <= b.volumeMl) {
                val span = b.volumeMl - a.volumeMl
                if (span <= 1e-9) return a.ph
                val t = (clamped - a.volumeMl) / span
                return a.ph + t * (b.ph - a.ph)
            }
        }
        return points.last().ph
    }
}

object TitrationEngine {
    private const val KW = 1.0e-14
    private const val SAMPLE_STEPS = 240

    fun computeCurve(
        system: TitrationSystem,
        analyteMolarity: Double,
        analyteVolumeMl: Double,
        titrantMolarity: Double,
        pka: Double,
        pka2: Double = 4.27,
        includeDiproticOverlay: Boolean = false,
    ): TitrationCurveResult {
        val ca0 = analyteMolarity.coerceIn(0.001, 5.0)
        val va = analyteVolumeMl.coerceIn(1.0, 500.0)
        val cb = titrantMolarity.coerceIn(0.001, 5.0)

        val eqVol = (ca0 * va) / cb
        val isDiprotic = system == TitrationSystem.DIPROTIC_ACID_STRONG_BASE
        val maxVol = if (isDiprotic) {
            maxOf(50.0, eqVol * 2.6)
        } else {
            maxOf(50.0, eqVol * 2.0)
        }

        val points = (0..SAMPLE_STEPS).map { step ->
            val v = (step.toDouble() / SAMPLE_STEPS) * maxVol
            TitrationPoint(v, solvePh(system, ca0, va, cb, v, pka, pka2))
        }

        val eqPh = solvePh(system, ca0, va, cb, eqVol, pka, pka2)
        val secondEqVol = if (isDiprotic) eqVol * 2.0 else null
        val secondEqPh = if (secondEqVol != null) {
            solvePh(system, ca0, va, cb, secondEqVol, pka, pka2)
        } else {
            null
        }
        val halfEqPh = when (system) {
            TitrationSystem.WEAK_ACID_STRONG_BASE,
            TitrationSystem.WEAK_BASE_STRONG_ACID,
            TitrationSystem.DIPROTIC_ACID_STRONG_BASE,
            -> pka
            TitrationSystem.STRONG_ACID_STRONG_BASE -> null
        }

        val indicator = when {
            (secondEqPh ?: eqPh) >= 7.8 -> "Phenolphthalein (8.2–10.0)"
            (secondEqPh ?: eqPh) <= 5.8 -> "Methyl Orange (3.1–4.4)"
            else -> "Bromothymol Blue (6.0–7.6)"
        }

        val overlayPoints = if (includeDiproticOverlay && !isDiprotic) {
            (0..SAMPLE_STEPS).map { step ->
                val v = (step.toDouble() / SAMPLE_STEPS) * maxVol
                TitrationPoint(
                    v,
                    solvePh(
                        TitrationSystem.DIPROTIC_ACID_STRONG_BASE,
                        ca0,
                        va,
                        cb,
                        v,
                        TitrationSystem.DIPROTIC_ACID_STRONG_BASE.defaultPka1,
                        TitrationSystem.DIPROTIC_ACID_STRONG_BASE.defaultPka2 ?: 4.27,
                    ),
                )
            }
        } else {
            emptyList()
        }

        return TitrationCurveResult(
            system = system,
            points = points,
            equivalenceVolumeMl = eqVol,
            equivalencePh = eqPh,
            secondEquivalenceVolumeMl = secondEqVol,
            secondEquivalencePh = secondEqPh,
            halfEquivalencePh = halfEqPh,
            maxVolumeMl = maxVol,
            recommendedIndicator = indicator,
            diproticOverlayPoints = overlayPoints,
        )
    }

    fun solvePh(
        system: TitrationSystem,
        ca0: Double,
        va: Double,
        cb: Double,
        vb: Double,
        pka: Double,
        pka2: Double = 4.27,
    ): Double {
        val totalV = va + vb
        val ca = (ca0 * va) / totalV
        val ct = (cb * vb) / totalV

        return when (system) {
            TitrationSystem.STRONG_ACID_STRONG_BASE -> {
                // [H+] - Kw/[H+] = ca - ct  =>  [H+]^2 - (ca-ct)[H+] - Kw = 0
                val netAcid = ca - ct
                val h = 0.5 * (netAcid + kotlin.math.sqrt(netAcid * netAcid + 4.0 * KW))
                (-log10(h.coerceAtLeast(1e-15))).coerceIn(0.0, 14.0)
            }
            TitrationSystem.WEAK_ACID_STRONG_BASE -> {
                val ka = 10.0.pow(-pka)
                bisectPh { h ->
                    val oh = KW / h
                    val aMinus = ca * (ka / (ka + h))
                    // Charge balance: [H+] + [Na+] - [OH-] - [A-] = 0
                    (h + ct) - (oh + aMinus)
                }
            }
            TitrationSystem.WEAK_BASE_STRONG_ACID -> {
                val ka = 10.0.pow(-pka)
                bisectPh { h ->
                    val oh = KW / h
                    val bhPlus = ca * (h / (ka + h))
                    // Charge balance: [H+] + [BH+] - [OH-] - [Cl-] = 0
                    (h + bhPlus) - (oh + ct)
                }
            }
            TitrationSystem.DIPROTIC_ACID_STRONG_BASE -> {
                val ka1 = 10.0.pow(-pka)
                val ka2 = 10.0.pow(-pka2.coerceAtLeast(pka + 0.5))
                bisectPh { h ->
                    val oh = KW / h
                    val denom = h * h + ka1 * h + ka1 * ka2
                    val alpha1 = (ka1 * h) / denom
                    val alpha2 = (ka1 * ka2) / denom
                    val anionCharge = ca * (alpha1 + 2.0 * alpha2)
                    (h + ct) - (oh + anionCharge)
                }
            }
        }
    }

    private inline fun bisectPh(chargeResidual: (h: Double) -> Double): Double {
        var lo = 0.0
        var hi = 14.0
        repeat(60) {
            val mid = 0.5 * (lo + hi)
            val h = 10.0.pow(-mid)
            val residual = chargeResidual(h)
            // As pH increases, h decreases, so positive-charge sum decreases relative to negative-charge sum.
            if (abs(residual) < 1e-16) return mid
            if (residual > 0.0) {
                lo = mid
            } else {
                hi = mid
            }
        }
        return 0.5 * (lo + hi)
    }
}
