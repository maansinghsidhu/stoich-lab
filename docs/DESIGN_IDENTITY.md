# StoichLab — Bespoke Design Identity (`docs/DESIGN_IDENTITY.md`)

## 1. Brand & Aesthetic Archetype
- **App Name:** StoichLab (`com.northfield.stoichlab`)
- **Design Archetype:** **Precision Scientific Glassware**
- **Mood:** Calibrated borosilicate analytical laboratory bench — crisp volumetric glassware tones, high-legibility graduated hairline borders (`1.dp`), phosphor-teal primary curves, spectral-violet indicator bands, and tabular monospace numeric readouts (`tnum`) that never jitter while typing or scrubbing.

## 2. Verified WCAG AA Color System (`>= 4.5:1` Contrast)
- **Light Mode (Daylight Bench)**
  - `background` / `surface`: `#F3F7F9` (Cool Borosilicate Paper)
  - `surfaceContainerLow`: `#FFFFFF` (Elevated Instrument Card)
  - `surfaceContainer`: `#EAF1F5` (Graduated Rail & Input Wells)
  - `surfaceContainerHigh`: `#DCE6EC` (Active Chip & Matrix Header)
  - `onSurface`: `#0F1D26` (~15.2:1 on `#F3F7F9`)
  - `onSurfaceVariant`: `#3D5260` (~7.6:1 on `#F3F7F9`)
  - `primary`: `#007266` (Calibrated Volumetric Teal — `5.84:1` on `#FFFFFF`, `5.42:1` on `#F3F7F9`)
  - `onPrimary`: `#FFFFFF` (`5.84:1`)
  - `primaryContainer`: `#CBECE7` · `onPrimaryContainer`: `#003B34`
  - `secondary`: `#5E35B1` (Spectral Indicator Violet — `8.06:1` with `#FFFFFF`, `7.50:1` on `#F3F7F9`)
  - `onSecondary`: `#FFFFFF`
  - `secondaryContainer`: `#E8DFF8` · `onSecondaryContainer`: `#2D1168`
  - `tertiary`: `#B45309` (Amber Equivalence Marker — `5.02:1` on `#FFFFFF`)
  - `error`: `#B3261E` · `onError`: `#FFFFFF`
  - `outline`: `#7A8E9B` · `outlineVariant`: `#C7D6DF`

- **Dark Mode (Spectroscopy Darkroom)**
  - `background` / `surface`: `#0B151E` (Deep Slate Lab)
  - `surfaceContainerLow`: `#101E2B` (Glassware Card)
  - `surfaceContainer`: `#152635` (Dimensional Rail)
  - `surfaceContainerHigh`: `#1E3447` (Elevated Matrix Cell)
  - `onSurface`: `#E6F0F5` (~15.0:1 on `#0B151E`)
  - `onSurfaceVariant`: `#9EB4C2` (~7.4:1 on `#0B151E`)
  - `primary`: `#4DB6AC` (`8.01:1` on `#0B151E`) · `onPrimary`: `#002520`
  - `primaryContainer`: `#004D44` · `onPrimaryContainer`: `#B2DFDB`
  - `secondary`: `#B39DDB` (`7.8:1` on `#0B151E`) · `onSecondary`: `#260D59`
  - `secondaryContainer`: `#3E2278` · `onSecondaryContainer`: `#EDE7F6`
  - `tertiary`: `#FBBF24` · `onTertiary`: `#3A2000`
  - `outline`: `#5E7585` · `outlineVariant`: `#243B4D`

- **Material You Dynamic Color:** Supported via an explicit optional toggle in Settings (`dynamicColorEnabled`, defaulting to `false` so StoichLab's signature Precision Scientific Glassware identity is immediately recognizable).

## 3. Typography Pairing & Tabular Numerals
- **Display & UI Sans:** `IBM Plex Sans` (`res/font/ibm_plex_sans_regular.ttf` with system sans fallback if font loading is unavailable in minimal test environments).
- **Chemical Formulae, Matrices & Numeric Metrics:** `IBM Plex Mono` (`res/font/ibm_plex_mono_regular.ttf`, `ibm_plex_mono_semibold.ttf`) with `fontFeatureSettings = "tnum"` on all molar masses, stoichiometric ratios, yields, pH values, and electron counts.
- **Font Scaling:** Verified up to `150%` (`1.5f` `fontScale`) using fluid `FlowRow` chips, wrapping multi-line headers, and scrollable cards with zero clipped text.

## 4. Bespoke UX Navigation Architecture
- **Multi-Card Workbench with Live Dimensional Rail:**
  - Persistent **Live Dimensional Rail** header strip showing active parsed formula (`g/mol`), balanced limiting reagent badge, or active titration equivalence point (`pH @ V_eq`), updating live as the user edits.
  - Responsive module rail (bottom graduated bar on phones `< 600dp`, left vertical rail on tablets `>= 600dp`) switching seamlessly between 4 workbenches:
    1. **Stoich** (Molar Mass Parser Card + Gauss-Jordan Balancer & Limiting Reagent Stepper Card + Gemini 2.5 Flash Photo-to-Stoich Lab Card)
    2. **Titration** (Interactive pH Titration S-Curve Canvas with equivalence-point crosshair scrub, buffer zone, indicator band, & multiprotic Pro overlay)
    3. **Orbitals** (Interactive 118-element Periodic Table + Animated Bohr Electron-Shell Orbital Canvas & Aufbau notation)
    4. **Workbooks** (Saved Lab Experiments, Titration Records, CSV/JSON/PDF Export, Play Billing v8 Pro Workbench, Tenant-Locked Cloud Sync & Settings)

## 5. Signature Custom `Canvas` & Tactile Haptics
1. **Interactive pH Titration S-Curve Plotter (`TitrationCurveCanvas`):** Custom Compose `Canvas` rendering smooth sigmoidal pH curve (`0..14`), graduated gridlines, indicator color transition band (Phenolphthalein / Bromothymol Blue / Methyl Orange), equivalence-point inflection marker, half-equivalence `pKa` marker, optional multiprotic comparison overlay, and horizontal drag/tap crosshair scrub with `HapticFeedbackType.TextHandleMove` when crossing the equivalence point.
2. **Animated Bohr Electron-Shell Orbital Canvas (`BohrOrbitalCanvas`):** Custom Compose `Canvas` animating concentric `K..Q` electron shells with distinct angular orbital velocities, pulsing nucleus atomic number badge, and valence-shell highlight.

## 6. Native Android Superpowers
- **Dynamic & Static App Shortcuts (`shortcuts.xml` + `ShortcutManagerCompat`):** Direct deep-link shortcuts into **Molar Mass Parser**, **Limiting Reagent**, **Titration Curve Lab**, and **Periodic Shell Lab**.
- **Jetpack Glance Home Screen Widget (`StoichLabWidget`):** Displays the active/latest stoichiometry molar mass or titration equivalence point right on the home screen with one-tap workbench launch.
