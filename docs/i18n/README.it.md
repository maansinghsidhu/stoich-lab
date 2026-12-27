# StoichLab (`com.northfield.stoichlab`)

**StoichLab** è un laboratorio chimico offline-first per Android che unisce un analizzatore di massa molare, un bilanciatore di reazioni Gauss-Jordan, un generatore di passaggi per reagente limitante, un tracciatore di curve di titolazione pH e un visualizzatore di orbitali di Bohr a 118 elementi.

## Funzionalità Principali
- **Massa Molare e Analizzatore di Formula:** Parentesi nidificate e notazione idrati (`CuSO4·5H2O`, `Ca3(PO4)2`, `K4[Fe(CN)6]`) con percentuali di massa elementare.
- **Bilanciamento Reazioni e Reagente Limitante:** Bilanciamento a nullspace Gauss-Jordan, massa residua in eccesso, resa teorica e percentuale, e analisi dimensionale passo-passo con condivisione CSV.
- **Tracciatore Curva S Titolazione pH:** Risolutore numerico di bilancio di carica su sistemi acido-base forti/deboli e diprotici con mirino di equivalenza.
- **Tavola Periodica a 118 Elementi e Laboratorio Orbitale:** `Canvas` animato dei gusci elettronici di Bohr, configurazioni di Aufbau e ricerca per categoria.
- **StoichLab Pro:** Estrazione foto-stechiometria multimodale Gemini 2.5 Flash, sovrapposizione titolazione diprotica, report PDF e sincronizzazione Cloud Firestore opzionale.
