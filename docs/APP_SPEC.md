# StoichLab (`stoich-lab`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #52 of 150 (Wave 2 · Position #22/30)
- **Package ID:** `com.northfield.stoichlab`
- **Google Play Title (`<= 30` chars):** `StoichLab: Stoichiometry Calc`
- **Cluster & Pillar:** `C1` — STEM, Licensing Exams, Chess, Aviation & Deep-Skill Mastery Studios (Pillar C — High-Habit Prosumer, Study, Mastery & Creator Workbenches)
- **Research Rubric Score:** **92/100**
- **Firebase Blaze Project:** `fleet-03-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `stoich-lab-ei196`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `stoich-lab`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#stoich-lab`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Step-by-step stoichiometry, titration curve & orbital lab
- **Competitor Gap Verified:** Play Store chemistry solvers lock equation steps behind weekly token paywalls and fail to show dimensional-analysis stoichiometry steps, while 3D virtual lab apps lag, crash, and gate basic reagents behind grindy game loops.
- **Primary ASO Keyword:** `stoichiometry molar mass calc`
- **Secondary ASO Keywords:** `limiting reagent calculator`, `titration curve lab android`, `electron shell periodic table`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Multi-Card Workbench with Live Dimensional Rail**
- **Design Archetype:** Precision Scientific Glassware
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F3F7F9` · Dark Surface: `#0B151E`
  - Primary Accent: `#00897B` · Secondary Accent: `#5E35B1`
- **Typography Pairing:** IBM Plex Sans + IBM Plex Mono (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive pH titration S-curve plotter with equivalence-point crosshair scrub and animated Bohr electron-shell orbital canvas
- **Native Android Superpower:** Dynamic App Shortcuts to launch Molar Mass Parser, Limiting Reagent, or Periodic Shell Lab
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
Kotlin chemical formula parser (nested parentheses/hydrates), exact rational-matrix Gauss-Jordan reaction balancer, limiting-reagent & theoretical-yield dimensional-analysis stepper, numerical Henderson-Hasselbalch / weak-acid-strong-base pH titration curve solver, and 118-element Aufbau electron-configuration renderer.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline molar-mass parser, Gauss-Jordan equation balancer & limiting-reagent step solver with zero ads
- Interactive 118-element periodic table with live animated Bohr electron-shell & orbital notation
- Single-experiment strong/weak acid-base titration S-curve plotter with equivalence point crosshair
- Step-by-step dimensional-analysis text & CSV worksheet share

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`stoichlab_pro_monthly`): `$4.99/mo`
  - Annual Subscription (`stoichlab_pro_yearly`): `$29.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`stoichlab_pro_lifetime`): `$49.99`
- **Pro Features:**
- Firebase AI Logic (gemini-2.5-flash) Photo-Picker stoichiometry problem extractor & lab-yield error analyzer
- Multi-device lab workbook & custom reaction preset sync via Firebase Auth + Cloud Firestore
- Branded PDF pre-lab stoichiometry & titration curve report export with LaTeX/CSV data tables
- Multi-protic titration comparison overlay & unlimited saved lab experiment workbooks
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  gemini-2.5-flash multimodal Photo-to-Stoichiometry Lab Parser (via zero-permission Android Photo Picker or typed equation) that extracts reactants/masses into structured JSON for step-by-step dimensional verification and lab error analysis.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`users/{uid}/lab_workbooks`, `users/{uid}/saved_titrations`, `users/{uid}/reaction_presets`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `android-qa-testing`
- `e2e-feature-qa`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-balance-equation-and-find-limiting-reagent.yaml`
- `.maestro/02-plot-titration-curve-equivalence.yaml`
- `.maestro/03-inspect-periodic-electron-shells.yaml`
