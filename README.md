# LecNote web

Version navigateur (Kotlin/Wasm + Compose Multiplatform) de l'appli Android LecNote
([lecnote](https://github.com/chaminaud/lecnote)) : lecture de notes, de rythmes, accords, statistiques.

## Lancer en local

```
./serve.sh            # construit si besoin, puis sert sur http://localhost:8090
./serve.sh --build    # force la reconstruction
```

Navigateurs : Chrome, Edge, Opera, Firefox (récents, WebAssembly GC requis).
Les réglages et statistiques sont gardés dans le navigateur (localStorage).

## Déploiement Runtipi

1. Compiler, construire l'image et la pousser dans la registry du serveur :
   ```
   ./push.sh             # registry 192.168.1.39:5000, tags :latest et :AAAAMMJJ-HHMM
   ```
   Options : `TAG=…`, `REGISTRY=hote:port`, `ENGINE=docker`, `SKIP_TESTS=1`.
2. Copier la définition de l'app (une seule fois, ou si elle change) :
   ```
   scp -r runtipi/apps/lecnote/* herve@192.168.1.39:/opt/runtipi/apps/_user/lecnote/
   ```
3. Dans Runtipi : installer « LecNote » (port 8094). **L'exposer avec un domaine en HTTPS** :
   le navigateur n'autorise le MIDI que sur une page sécurisée (`http://192.168.1.39:8094` fonctionne,
   mais sans piano MIDI).
4. Mise à jour : relancer `./push.sh`, puis redémarrer l'app dans Runtipi (`force_pull`).

## Brancher un piano électronique

| Solution | Comment | Remarques |
|---|---|---|
| **USB (Web MIDI)** — recommandé | Câble USB du piano (prise « USB to Host ») vers l'ordinateur. Au premier lancement le navigateur demande l'autorisation MIDI : accepter. | Aucun pilote sur Windows / macOS / Linux pour un clavier « class compliant » (la quasi-totalité). Détection automatique, même en cours d'exercice. Notes horodatées par le navigateur : précis pour le rythme. Chrome, Edge, Opera, Firefox ; **pas Safari ni iPhone/iPad**. |
| Piano avec prises MIDI DIN (5 broches) | Interface USB-MIDI (≈ 15–30 €) : « MIDI OUT » du piano → « IN » de l'interface. | Se comporte ensuite comme la solution USB. |
| Bluetooth MIDI | Appairer le piano dans le système (macOS : Configuration audio et MIDI ; Windows 11 / Android : réglages Bluetooth), puis il apparaît dans Web MIDI. | Un peu plus de latence (10–30 ms) : bien pour les notes et accords, moins idéal pour le rythme (compenser avec la calibration). |
| Téléphone / tablette Android | Chrome Android + adaptateur USB-C OTG vers le câble du piano. | Ou utiliser directement l'appli Android, qui gère aussi le MIDI. |

Sans piano : souris / écran tactile sur le clavier affiché, et **barre d'espace** pour taper les rythmes.

Si l'accès MIDI a été refusé : icône à gauche de la barre d'adresse → autoriser « Appareils MIDI », puis Réglages → « Activer le MIDI ».
Le MIDI exige un contexte sécurisé : `localhost` convient ; en ligne il faudrait du HTTPS.

## Organisation

- `core/` — logique musicale commune, copiée de l'appli Android (notes, armures, rythmes, accords,
  générateurs, notation des frappes, mise en page rythmique). Testée sur JVM : `./gradlew :core:jvmTest`.
- `app/src/wasmJsMain/kotlin` — exercices et écrans (repris de l'appli Android), stockage, ponts JS.
- `app/src/wasmJsMain/resources/audio.js` — son (Web Audio : piano synthétisé, métronome, programmation précise).
- `app/src/wasmJsMain/resources/midi.js` — Web MIDI et barre d'espace.

Symboles musicaux : polices Bravura et Bravura Text (Steinberg), licence SIL OFL 1.1 (`Bravura-OFL.txt`).
