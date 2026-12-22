# Enregistreur (phonographe)

Application Android qui enregistre ce que captent les appareils auditifs, avec repli automatique
sur le micro du téléphone, pour réécouter plus tard. Rien n'est sonore : tout s'affiche à l'écran ou vibre.
Téléphone de référence : Pixel 10 sous GrapheneOS, Android 16 minimum, portrait uniquement.
Maquettes : canvas « Enregistreur Appareils Auditifs » · Glossaire : [CONTEXT.md](CONTEXT.md).

## Développer

- Kotlin + Jetpack Compose (Material 3), JDK 17, Android 16+ (minSdk 36).
- Police : Atkinson Hyperlegible (`app/src/main/res/font`, licence OFL).
- Textes d'interface : `app/src/main/res/values/strings.xml`, repris mot pour mot des maquettes.
- Tests : `./gradlew :app:testDebugUnitTest`
- Captures d'écran de tous les écrans, sur un profil Pixel 10 :
  `./gradlew :app:recordPaparazziDebug`, puis voir `app/src/test/snapshots/images/`.
- Aperçus Android Studio : `ui/Samples.kt`.

L'enregistreur et le lecteur sont pour l'instant des démonstrations (`recording/DemoRecorder.kt`) : ils font vivre
les écrans sans capter de son. La connexion des appareils, les vibrations et les notifications sont réelles.
Diagnostic du micro : appui long sur le titre « Enregistreur ».

## Publier une version

1. Sur `main`, créer une release GitHub avec un nouveau tag `vX.Y.Z`, supérieur au précédent.
2. La CI construit l'APK signé et l'attache à la release sous le nom `phonographe.apk`.
3. Le lien de téléchargement ne change jamais :
   https://github.com/PFayoux/phonographe/releases/latest/download/phonographe.apk

La signature utilise un keystore unique (secrets `RELEASE_KEYSTORE_BASE64`,
`RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`).
Le garder précieusement : sans lui, impossible de mettre à jour l'appli sans la désinstaller.
