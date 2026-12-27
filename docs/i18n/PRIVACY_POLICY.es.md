# Política de Privacidad — StoichLab

**Fecha de vigencia:** 27 de diciembre de 2026  
**Desarrollador:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Dirección:** 89 Queens Head Road, Birmingham, Reino Unido  

## 1. Funcionamiento sin conexión y sin cuenta obligatoria
StoichLab realiza el análisis de masa molar, el balanceo de ecuaciones químicas, la estequiometría de reactivos limitantes, la resolución de curvas de titulación de pH y el renderizado orbital periódico **100% de manera local en tu dispositivo**. Nunca necesitas crear una cuenta ni iniciar sesión para usar las herramientas principales de laboratorio.

## 2. Permisos
StoichLab solicita **cero permisos sensibles en tiempo de ejecución** (sin cámara, contactos, ubicación o acceso a almacenamiento en segundo plano). Al usar el extractor opcional de fotos Pro con IA, StoichLab utiliza el selector de fotos de Android (sin permisos), por lo que solo se procesa la imagen que seleccionas explícitamente.

## 3. Sincronización en la nube opcional y procesamiento de IA
- **Inicio de sesión con Google y sincronización con Cloud Firestore (Opcional):** Si decides iniciar sesión mediante Google Credential Manager, tu identidad de Firebase Authentication (`stoich-lab-ei196`) y los cuadernos sincronizados se almacenan estrictamente bajo tu ruta de usuario privada en la base de datos Firestore de `stoich-lab`.
- **Firebase AI Logic (Gemini 2.5 Flash):** Al enviar una foto de laboratorio o un problema estequiométrico en modo Pro, solo esa imagen o texto seleccionado se envía a Google Gemini a través de Firebase AI Logic para extraer los datos estequiométricos.
- **Facturación de Google Play:** Las suscripciones y desbloqueos vitalicios se procesan directamente a través de Google Play. Northfield Software LTD no recopila ni almacena datos de tarjetas de pago.

## 4. Eliminación de datos y contacto
Puedes eliminar los cuadernos locales en cualquier momento dentro de la pestaña Cuadernos, cerrar sesión o solicitar la eliminación completa de tu cuenta en la nube y registros enviando un correo a `maanindersinghsidhu@gmail.com`.
