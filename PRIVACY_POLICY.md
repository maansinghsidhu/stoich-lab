# Privacy Policy — StoichLab

**Effective Date:** December 27, 2026  
**Developer:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Address:** 89 Queens Head Road, Birmingham, UK  

## 1. Offline-First & Zero Mandatory Account
StoichLab performs molar mass parsing, chemical equation balancing, limiting-reagent stoichiometry, pH titration curve solving, and periodic orbital rendering **100% locally on your device**. You never need to create an account or sign in to use the core laboratory tools.

## 2. Permissions
StoichLab requests **zero sensitive runtime permissions** (no camera, contacts, location, or background storage access). When using the optional Pro AI lab photo extractor, StoichLab uses the zero-permission Android Photo Picker so only the image you explicitly select is processed.

## 3. Optional Cloud Sync & AI Processing
- **Google Sign-In & Cloud Firestore Sync (Optional):** If you choose to sign in via Google Credential Manager, your Firebase Authentication identity (`stoich-lab-ei196`) and synced lab workbooks are stored strictly under your private user path in the `stoich-lab` Firestore database.
- **Firebase AI Logic (Gemini 2.5 Flash):** When you submit a lab photo or equation prompt in Pro mode, only that selected prompt or image is sent to Google Gemini via Firebase AI Logic to extract stoichiometry data.
- **Google Play Billing:** Subscriptions and lifetime unlocks are processed directly by Google Play. Northfield Software LTD does not collect or store payment card details.

## 4. Data Deletion & Contact
You may delete local workbooks anytime inside the Workbooks tab, sign out, or request complete cloud account/record deletion by emailing `maanindersinghsidhu@gmail.com`.
