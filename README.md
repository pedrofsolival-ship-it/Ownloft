# Ownloft

**Português** | [English](#english)

Leitor de música para Android que funciona **100% offline** com os ficheiros de áudio guardados no telemóvel.

- Não pede acesso à Internet (a permissão é removida e o build falha se alguma biblioteca a tentar adicionar).
- Sem anúncios, sem contas, sem recolha de dados.
- Apenas lê as suas músicas: nunca as altera, move ou apaga.

## Estado

| Fase | Conteúdo | Estado |
|---|---|---|
| 1 | Ler músicas e reproduzir em segundo plano | Em revisão |
| 2 | Biblioteca, playlists personalizáveis e pesquisa | Por fazer |
| 3 | Fila, aleatório, repetição, temporizador, equalizador, retoma | Por fazer |
| 4 | Design final, ícone, testes e APK | Por fazer |

## Tecnologia

Kotlin, Jetpack Compose, Material 3, Media3 (ExoPlayer e MediaSessionService) e Room. minSdk 26 (Android 8.0).

## Compilar

Requer JDK 17 e Android SDK (platform 36).

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

O APK fica em `app/build/outputs/apk/debug/app-debug.apk`. Cada envio para o GitHub também gera o APK no separador **Actions** (artefacto `ownloft-debug-apk`).

## Privacidade

Ver acima: nenhuma ligação de rede, nenhuma telemetria. Os dados da aplicação (playlists, favoritos) ficam apenas no telemóvel e estão excluídos das cópias de segurança na nuvem.

## Licença

[MIT](LICENSE)

---

## English

Music player for Android that works **100% offline** with the audio files stored on your phone.

- No Internet permission (it is removed, and the build fails if any library tries to add it).
- No ads, no accounts, no data collection.
- Read-only access to your music: files are never changed, moved or deleted.

### Status

| Phase | Scope | Status |
|---|---|---|
| 1 | Read music and play in the background | In review |
| 2 | Library, customisable playlists and search | To do |
| 3 | Queue, shuffle, repeat, sleep timer, equaliser, resume | To do |
| 4 | Final design, icon, tests and APK | To do |

### Tech stack

Kotlin, Jetpack Compose, Material 3, Media3 (ExoPlayer and MediaSessionService) and Room. minSdk 26 (Android 8.0).

### Build

Requires JDK 17 and the Android SDK (platform 36).

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Every push to GitHub also builds the APK in the **Actions** tab (artifact `ownloft-debug-apk`).

### License

[MIT](LICENSE)
