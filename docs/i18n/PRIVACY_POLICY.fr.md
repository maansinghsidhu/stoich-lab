# Politique de Confidentialité — StoichLab

**Date d'entrée en vigueur :** 27 décembre 2026  
**Développeur :** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Adresse :** 89 Queens Head Road, Birmingham, Royaume-Uni  

## 1. Fonctionnement hors ligne et sans compte obligatoire
StoichLab effectue l'analyse de masse molaire, l'équilibrage d'équations chimiques, la stœchiométrie des réactifs limitants, la résolution des courbes de titrage pH et le rendu orbital périodique **100% localement sur votre appareil**. Vous n'avez jamais besoin de créer un compte ni de vous connecter pour utiliser les outils de laboratoire principaux.

## 2. Autorisations
StoichLab demande **zéro autorisation sensible au moment de l'exécution** (pas de caméra, contacts, localisation ou accès au stockage en arrière-plan). Lors de l'utilisation de l'extracteur de photos Pro avec IA, StoichLab utilise le sélecteur de photos Android (sans autorisation), garantissant que seule l'image sélectionnée explicitement est traitée.

## 3. Synchronisation cloud facultative et traitement par IA
- **Connexion Google et synchronisation Cloud Firestore (Facultatif) :** Si vous choisissez de vous connecter via Google Credential Manager, votre identité Firebase Authentication (`stoich-lab-ei196`) et vos cahiers synchronisés sont stockés strictement sous votre chemin utilisateur privé dans la base de données Firestore de `stoich-lab`.
- **Firebase AI Logic (Gemini 2.5 Flash) :** Lorsque vous soumettez une photo de laboratoire ou une consigne stœchiométrique en mode Pro, seule cette image ou ce texte sélectionné est envoyé à Google Gemini via Firebase AI Logic pour en extraire les données stœchiométriques.
- **Facturation Google Play :** Les abonnements et déblocages à vie sont traités directement par Google Play. Northfield Software LTD ne collecte ni ne stocke aucun détail de carte de paiement.

## 4. Suppression des données et contact
Vous pouvez supprimer vos cahiers locaux à tout moment dans l'onglet Cahiers, vous déconnecter ou demander la suppression complète de votre compte cloud et de vos enregistrements en envoyant un e-mail à `maanindersinghsidhu@gmail.com`.
