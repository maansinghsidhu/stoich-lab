package com.northfield.stoichlab.domain

enum class ElementCategory(val label: String) {
    ALKALI_METAL("Alkali Metal"),
    ALKALINE_EARTH("Alkaline Earth"),
    TRANSITION_METAL("Transition Metal"),
    POST_TRANSITION("Post-Transition"),
    METALLOID("Metalloid"),
    NONMETAL("Nonmetal"),
    HALOGEN("Halogen"),
    NOBLE_GAS("Noble Gas"),
    LANTHANIDE("Lanthanide"),
    ACTINIDE("Actinide"),
}

data class ElementInfo(
    val atomicNumber: Int,
    val symbol: String,
    val name: String,
    val atomicMass: Double,
    val category: ElementCategory,
    val period: Int,
    val group: Int,
    val electronegativity: Double?,
    val shells: List<Int>,
    val aufbauConfig: String,
) {
    val valenceElectrons: Int
        get() = shells.lastOrNull() ?: 0
}

object PeriodicTableData {
    private data class Subshell(val n: Int, val lChar: Char, val capacity: Int)

    private val aufbauOrder = listOf(
        Subshell(1, 's', 2),
        Subshell(2, 's', 2),
        Subshell(2, 'p', 6),
        Subshell(3, 's', 2),
        Subshell(3, 'p', 6),
        Subshell(4, 's', 2),
        Subshell(3, 'd', 10),
        Subshell(4, 'p', 6),
        Subshell(5, 's', 2),
        Subshell(4, 'd', 10),
        Subshell(5, 'p', 6),
        Subshell(6, 's', 2),
        Subshell(4, 'f', 14),
        Subshell(5, 'd', 10),
        Subshell(6, 'p', 6),
        Subshell(7, 's', 2),
        Subshell(5, 'f', 14),
        Subshell(6, 'd', 10),
        Subshell(7, 'p', 6),
    )

    // Real experimental ground-state shell overrides for Aufbau exceptions
    private val shellOverrides: Map<Int, List<Int>> = mapOf(
        24 to listOf(2, 8, 13, 1),
        29 to listOf(2, 8, 18, 1),
        41 to listOf(2, 8, 18, 12, 1),
        42 to listOf(2, 8, 18, 13, 1),
        44 to listOf(2, 8, 18, 15, 1),
        45 to listOf(2, 8, 18, 16, 1),
        46 to listOf(2, 8, 18, 18),
        47 to listOf(2, 8, 18, 18, 1),
        57 to listOf(2, 8, 18, 18, 9, 2),
        58 to listOf(2, 8, 18, 19, 9, 2),
        64 to listOf(2, 8, 18, 25, 9, 2),
        78 to listOf(2, 8, 18, 32, 17, 1),
        79 to listOf(2, 8, 18, 32, 18, 1),
        89 to listOf(2, 8, 18, 32, 18, 9, 2),
        90 to listOf(2, 8, 18, 32, 18, 10, 2),
        91 to listOf(2, 8, 18, 32, 20, 9, 2),
        92 to listOf(2, 8, 18, 32, 21, 9, 2),
        93 to listOf(2, 8, 18, 32, 22, 9, 2),
        96 to listOf(2, 8, 18, 32, 25, 9, 2),
        103 to listOf(2, 8, 18, 32, 32, 8, 3),
    )

    private val configOverrides: Map<Int, String> = mapOf(
        24 to "[Ar] 3d5 4s1",
        29 to "[Ar] 3d10 4s1",
        41 to "[Kr] 4d4 5s1",
        42 to "[Kr] 4d5 5s1",
        44 to "[Kr] 4d7 5s1",
        45 to "[Kr] 4d8 5s1",
        46 to "[Kr] 4d10",
        47 to "[Kr] 4d10 5s1",
        57 to "[Xe] 5d1 6s2",
        58 to "[Xe] 4f1 5d1 6s2",
        64 to "[Xe] 4f7 5d1 6s2",
        78 to "[Xe] 4f14 5d9 6s1",
        79 to "[Xe] 4f14 5d10 6s1",
        89 to "[Rn] 6d1 7s2",
        90 to "[Rn] 6d2 7s2",
        91 to "[Rn] 5f2 6d1 7s2",
        92 to "[Rn] 5f3 6d1 7s2",
        93 to "[Rn] 5f4 6d1 7s2",
        96 to "[Rn] 5f7 6d1 7s2",
        103 to "[Rn] 5f14 7s2 7p1",
    )

    private fun computeShellsAndConfig(z: Int): Pair<List<Int>, String> {
        val overrideShells = shellOverrides[z]
        var remaining = z
        val shellCounts = IntArray(7)
        val subshells = mutableListOf<Pair<Subshell, Int>>()
        for (sub in aufbauOrder) {
            if (remaining <= 0) break
            val fill = minOf(remaining, sub.capacity)
            shellCounts[sub.n - 1] += fill
            subshells += sub to fill
            remaining -= fill
        }
        val computedShells = shellCounts.takeWhile { it > 0 }
        val finalShells = overrideShells ?: computedShells
        val overrideCfg = configOverrides[z]
        if (overrideCfg != null) {
            return finalShells to formatSuperscripts(overrideCfg)
        }
        val (prefix, startIdx) = when {
            z > 86 -> "[Rn] " to 15
            z > 54 -> "[Xe] " to 11
            z > 36 -> "[Kr] " to 8
            z > 18 -> "[Ar] " to 5
            z > 10 -> "[Ne] " to 3
            z > 2 -> "[He] " to 1
            else -> "" to 0
        }
        val tail = subshells.drop(startIdx).joinToString(" ") { (sub, count) ->
            "${sub.n}${sub.lChar}${toSuperscript(count)}"
        }
        return finalShells to (prefix + tail).trim()
    }

    private fun toSuperscript(n: Int): String = n.toString().map { ch ->
        when (ch) {
            '0' -> '⁰'
            '1' -> '¹'
            '2' -> '²'
            '3' -> '³'
            '4' -> '⁴'
            '5' -> '⁵'
            '6' -> '⁶'
            '7' -> '⁷'
            '8' -> '⁸'
            '9' -> '⁹'
            else -> ch
        }
    }.joinToString("")

    private fun formatSuperscripts(raw: String): String {
        return Regex("([spdf])(\\d+)").replace(raw) { m ->
            "${m.groupValues[1]}${toSuperscript(m.groupValues[2].toInt())}"
        }
    }

    private fun el(
        z: Int,
        symbol: String,
        name: String,
        mass: Double,
        cat: ElementCategory,
        period: Int,
        group: Int,
        en: Double?,
    ): ElementInfo {
        val (shells, config) = computeShellsAndConfig(z)
        return ElementInfo(
            atomicNumber = z,
            symbol = symbol,
            name = name,
            atomicMass = mass,
            category = cat,
            period = period,
            group = group,
            electronegativity = en,
            shells = shells,
            aufbauConfig = config,
        )
    }

    val elements: List<ElementInfo> = listOf(
        el(1, "H", "Hydrogen", 1.008, ElementCategory.NONMETAL, 1, 1, 2.20),
        el(2, "He", "Helium", 4.0026, ElementCategory.NOBLE_GAS, 1, 18, null),
        el(3, "Li", "Lithium", 6.94, ElementCategory.ALKALI_METAL, 2, 1, 0.98),
        el(4, "Be", "Beryllium", 9.0122, ElementCategory.ALKALINE_EARTH, 2, 2, 1.57),
        el(5, "B", "Boron", 10.81, ElementCategory.METALLOID, 2, 13, 2.04),
        el(6, "C", "Carbon", 12.011, ElementCategory.NONMETAL, 2, 14, 2.55),
        el(7, "N", "Nitrogen", 14.007, ElementCategory.NONMETAL, 2, 15, 3.04),
        el(8, "O", "Oxygen", 15.999, ElementCategory.NONMETAL, 2, 16, 3.44),
        el(9, "F", "Fluorine", 18.998, ElementCategory.HALOGEN, 2, 17, 3.98),
        el(10, "Ne", "Neon", 20.180, ElementCategory.NOBLE_GAS, 2, 18, null),
        el(11, "Na", "Sodium", 22.990, ElementCategory.ALKALI_METAL, 3, 1, 0.93),
        el(12, "Mg", "Magnesium", 24.305, ElementCategory.ALKALINE_EARTH, 3, 2, 1.31),
        el(13, "Al", "Aluminum", 26.982, ElementCategory.POST_TRANSITION, 3, 13, 1.61),
        el(14, "Si", "Silicon", 28.085, ElementCategory.METALLOID, 3, 14, 1.90),
        el(15, "P", "Phosphorus", 30.974, ElementCategory.NONMETAL, 3, 15, 2.19),
        el(16, "S", "Sulfur", 32.06, ElementCategory.NONMETAL, 3, 16, 2.58),
        el(17, "Cl", "Chlorine", 35.45, ElementCategory.HALOGEN, 3, 17, 3.16),
        el(18, "Ar", "Argon", 39.948, ElementCategory.NOBLE_GAS, 3, 18, null),
        el(19, "K", "Potassium", 39.098, ElementCategory.ALKALI_METAL, 4, 1, 0.82),
        el(20, "Ca", "Calcium", 40.078, ElementCategory.ALKALINE_EARTH, 4, 2, 1.00),
        el(21, "Sc", "Scandium", 44.956, ElementCategory.TRANSITION_METAL, 4, 3, 1.36),
        el(22, "Ti", "Titanium", 47.867, ElementCategory.TRANSITION_METAL, 4, 4, 1.54),
        el(23, "V", "Vanadium", 50.942, ElementCategory.TRANSITION_METAL, 4, 5, 1.63),
        el(24, "Cr", "Chromium", 51.996, ElementCategory.TRANSITION_METAL, 4, 6, 1.66),
        el(25, "Mn", "Manganese", 54.938, ElementCategory.TRANSITION_METAL, 4, 7, 1.55),
        el(26, "Fe", "Iron", 55.845, ElementCategory.TRANSITION_METAL, 4, 8, 1.83),
        el(27, "Co", "Cobalt", 58.933, ElementCategory.TRANSITION_METAL, 4, 9, 1.88),
        el(28, "Ni", "Nickel", 58.693, ElementCategory.TRANSITION_METAL, 4, 10, 1.91),
        el(29, "Cu", "Copper", 63.546, ElementCategory.TRANSITION_METAL, 4, 11, 1.90),
        el(30, "Zn", "Zinc", 65.38, ElementCategory.TRANSITION_METAL, 4, 12, 1.65),
        el(31, "Ga", "Gallium", 69.723, ElementCategory.POST_TRANSITION, 4, 13, 1.81),
        el(32, "Ge", "Germanium", 72.630, ElementCategory.METALLOID, 4, 14, 2.01),
        el(33, "As", "Arsenic", 74.922, ElementCategory.METALLOID, 4, 15, 2.18),
        el(34, "Se", "Selenium", 78.971, ElementCategory.NONMETAL, 4, 16, 2.55),
        el(35, "Br", "Bromine", 79.904, ElementCategory.HALOGEN, 4, 17, 2.96),
        el(36, "Kr", "Krypton", 83.798, ElementCategory.NOBLE_GAS, 4, 18, 3.00),
        el(37, "Rb", "Rubidium", 85.468, ElementCategory.ALKALI_METAL, 5, 1, 0.82),
        el(38, "Sr", "Strontium", 87.62, ElementCategory.ALKALINE_EARTH, 5, 2, 0.95),
        el(39, "Y", "Yttrium", 88.906, ElementCategory.TRANSITION_METAL, 5, 3, 1.22),
        el(40, "Zr", "Zirconium", 91.224, ElementCategory.TRANSITION_METAL, 5, 4, 1.33),
        el(41, "Nb", "Niobium", 92.906, ElementCategory.TRANSITION_METAL, 5, 5, 1.60),
        el(42, "Mo", "Molybdenum", 95.95, ElementCategory.TRANSITION_METAL, 5, 6, 2.16),
        el(43, "Tc", "Technetium", 98.0, ElementCategory.TRANSITION_METAL, 5, 7, 1.90),
        el(44, "Ru", "Ruthenium", 101.07, ElementCategory.TRANSITION_METAL, 5, 8, 2.20),
        el(45, "Rh", "Rhodium", 102.91, ElementCategory.TRANSITION_METAL, 5, 9, 2.28),
        el(46, "Pd", "Palladium", 106.42, ElementCategory.TRANSITION_METAL, 5, 10, 2.20),
        el(47, "Ag", "Silver", 107.87, ElementCategory.TRANSITION_METAL, 5, 11, 1.93),
        el(48, "Cd", "Cadmium", 112.41, ElementCategory.TRANSITION_METAL, 5, 12, 1.69),
        el(49, "In", "Indium", 114.82, ElementCategory.POST_TRANSITION, 5, 13, 1.78),
        el(50, "Sn", "Tin", 118.71, ElementCategory.POST_TRANSITION, 5, 14, 1.96),
        el(51, "Sb", "Antimony", 121.76, ElementCategory.METALLOID, 5, 15, 2.05),
        el(52, "Te", "Tellurium", 127.60, ElementCategory.METALLOID, 5, 16, 2.10),
        el(53, "I", "Iodine", 126.90, ElementCategory.HALOGEN, 5, 17, 2.66),
        el(54, "Xe", "Xenon", 131.29, ElementCategory.NOBLE_GAS, 5, 18, 2.60),
        el(55, "Cs", "Cesium", 132.91, ElementCategory.ALKALI_METAL, 6, 1, 0.79),
        el(56, "Ba", "Barium", 137.33, ElementCategory.ALKALINE_EARTH, 6, 2, 0.89),
        el(57, "La", "Lanthanum", 138.91, ElementCategory.LANTHANIDE, 6, 3, 1.10),
        el(58, "Ce", "Cerium", 140.12, ElementCategory.LANTHANIDE, 6, 3, 1.12),
        el(59, "Pr", "Praseodymium", 140.91, ElementCategory.LANTHANIDE, 6, 3, 1.13),
        el(60, "Nd", "Neodymium", 144.24, ElementCategory.LANTHANIDE, 6, 3, 1.14),
        el(61, "Pm", "Promethium", 145.0, ElementCategory.LANTHANIDE, 6, 3, 1.13),
        el(62, "Sm", "Samarium", 150.36, ElementCategory.LANTHANIDE, 6, 3, 1.17),
        el(63, "Eu", "Europium", 151.96, ElementCategory.LANTHANIDE, 6, 3, 1.20),
        el(64, "Gd", "Gadolinium", 157.25, ElementCategory.LANTHANIDE, 6, 3, 1.20),
        el(65, "Tb", "Terbium", 158.93, ElementCategory.LANTHANIDE, 6, 3, 1.10),
        el(66, "Dy", "Dysprosium", 162.50, ElementCategory.LANTHANIDE, 6, 3, 1.22),
        el(67, "Ho", "Holmium", 164.93, ElementCategory.LANTHANIDE, 6, 3, 1.23),
        el(68, "Er", "Erbium", 167.26, ElementCategory.LANTHANIDE, 6, 3, 1.24),
        el(69, "Tm", "Thulium", 168.93, ElementCategory.LANTHANIDE, 6, 3, 1.25),
        el(70, "Yb", "Ytterbium", 173.05, ElementCategory.LANTHANIDE, 6, 3, 1.10),
        el(71, "Lu", "Lutetium", 174.97, ElementCategory.LANTHANIDE, 6, 3, 1.27),
        el(72, "Hf", "Hafnium", 178.49, ElementCategory.TRANSITION_METAL, 6, 4, 1.30),
        el(73, "Ta", "Tantalum", 180.95, ElementCategory.TRANSITION_METAL, 6, 5, 1.50),
        el(74, "W", "Tungsten", 183.84, ElementCategory.TRANSITION_METAL, 6, 6, 2.36),
        el(75, "Re", "Rhenium", 186.21, ElementCategory.TRANSITION_METAL, 6, 7, 1.90),
        el(76, "Os", "Osmium", 190.23, ElementCategory.TRANSITION_METAL, 6, 8, 2.20),
        el(77, "Ir", "Iridium", 192.22, ElementCategory.TRANSITION_METAL, 6, 9, 2.20),
        el(78, "Pt", "Platinum", 195.08, ElementCategory.TRANSITION_METAL, 6, 10, 2.28),
        el(79, "Au", "Gold", 196.97, ElementCategory.TRANSITION_METAL, 6, 11, 2.54),
        el(80, "Hg", "Mercury", 200.59, ElementCategory.TRANSITION_METAL, 6, 12, 2.00),
        el(81, "Tl", "Thallium", 204.38, ElementCategory.POST_TRANSITION, 6, 13, 1.62),
        el(82, "Pb", "Lead", 207.2, ElementCategory.POST_TRANSITION, 6, 14, 2.33),
        el(83, "Bi", "Bismuth", 208.98, ElementCategory.POST_TRANSITION, 6, 15, 2.02),
        el(84, "Po", "Polonium", 209.0, ElementCategory.POST_TRANSITION, 6, 16, 2.00),
        el(85, "At", "Astatine", 210.0, ElementCategory.HALOGEN, 6, 17, 2.20),
        el(86, "Rn", "Radon", 222.0, ElementCategory.NOBLE_GAS, 6, 18, 2.20),
        el(87, "Fr", "Francium", 223.0, ElementCategory.ALKALI_METAL, 7, 1, 0.70),
        el(88, "Ra", "Radium", 226.0, ElementCategory.ALKALINE_EARTH, 7, 2, 0.90),
        el(89, "Ac", "Actinium", 227.0, ElementCategory.ACTINIDE, 7, 3, 1.10),
        el(90, "Th", "Thorium", 232.04, ElementCategory.ACTINIDE, 7, 3, 1.30),
        el(91, "Pa", "Protactinium", 231.04, ElementCategory.ACTINIDE, 7, 3, 1.50),
        el(92, "U", "Uranium", 238.03, ElementCategory.ACTINIDE, 7, 3, 1.38),
        el(93, "Np", "Neptunium", 237.0, ElementCategory.ACTINIDE, 7, 3, 1.36),
        el(94, "Pu", "Plutonium", 244.0, ElementCategory.ACTINIDE, 7, 3, 1.28),
        el(95, "Am", "Americium", 243.0, ElementCategory.ACTINIDE, 7, 3, 1.30),
        el(96, "Cm", "Curium", 247.0, ElementCategory.ACTINIDE, 7, 3, 1.30),
        el(97, "Bk", "Berkelium", 247.0, ElementCategory.ACTINIDE, 7, 3, 1.30),
        el(98, "Cf", "Californium", 251.0, ElementCategory.ACTINIDE, 7, 3, 1.30),
        el(99, "Es", "Einsteinium", 252.0, ElementCategory.ACTINIDE, 7, 3, 1.30),
        el(100, "Fm", "Fermium", 257.0, ElementCategory.ACTINIDE, 7, 3, 1.30),
        el(101, "Md", "Mendelevium", 258.0, ElementCategory.ACTINIDE, 7, 3, 1.30),
        el(102, "No", "Nobelium", 259.0, ElementCategory.ACTINIDE, 7, 3, 1.30),
        el(103, "Lr", "Lawrencium", 266.0, ElementCategory.ACTINIDE, 7, 3, 1.30),
        el(104, "Rf", "Rutherfordium", 267.0, ElementCategory.TRANSITION_METAL, 7, 4, null),
        el(105, "Db", "Dubnium", 268.0, ElementCategory.TRANSITION_METAL, 7, 5, null),
        el(106, "Sg", "Seaborgium", 269.0, ElementCategory.TRANSITION_METAL, 7, 6, null),
        el(107, "Bh", "Bohrium", 270.0, ElementCategory.TRANSITION_METAL, 7, 7, null),
        el(108, "Hs", "Hassium", 277.0, ElementCategory.TRANSITION_METAL, 7, 8, null),
        el(109, "Mt", "Meitnerium", 278.0, ElementCategory.TRANSITION_METAL, 7, 9, null),
        el(110, "Ds", "Darmstadtium", 281.0, ElementCategory.TRANSITION_METAL, 7, 10, null),
        el(111, "Rg", "Roentgenium", 282.0, ElementCategory.TRANSITION_METAL, 7, 11, null),
        el(112, "Cn", "Copernicium", 285.0, ElementCategory.TRANSITION_METAL, 7, 12, null),
        el(113, "Nh", "Nihonium", 286.0, ElementCategory.POST_TRANSITION, 7, 13, null),
        el(114, "Fl", "Flerovium", 289.0, ElementCategory.POST_TRANSITION, 7, 14, null),
        el(115, "Mc", "Moscovium", 290.0, ElementCategory.POST_TRANSITION, 7, 15, null),
        el(116, "Lv", "Livermorium", 293.0, ElementCategory.POST_TRANSITION, 7, 16, null),
        el(117, "Ts", "Tennessine", 294.0, ElementCategory.HALOGEN, 7, 17, null),
        el(118, "Og", "Oganesson", 294.0, ElementCategory.NOBLE_GAS, 7, 18, null),
    )

    private val bySymbolMap: Map<String, ElementInfo> = elements.associateBy { it.symbol }
    private val byNumberMap: Map<Int, ElementInfo> = elements.associateBy { it.atomicNumber }

    fun bySymbol(symbol: String): ElementInfo? = bySymbolMap[symbol]

    fun byAtomicNumber(z: Int): ElementInfo? = byNumberMap[z]

    fun search(query: String, category: ElementCategory? = null): List<ElementInfo> {
        val trimmed = query.trim().lowercase()
        return elements.filter { el ->
            val catMatch = category == null || el.category == category
            val textMatch = trimmed.isEmpty() ||
                el.symbol.lowercase().contains(trimmed) ||
                el.name.lowercase().contains(trimmed) ||
                el.atomicNumber.toString() == trimmed
            catMatch && textMatch
        }
    }
}
