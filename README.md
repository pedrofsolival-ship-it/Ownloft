<p align="center"><img src="docs/logo.svg" width="120" alt="Ownloft logo"></p>

# Ownloft

**Português** | [English](#english)

Leitor de música para Android que funciona **100% offline** com os ficheiros de áudio guardados no telemóvel.

- Não pede acesso à Internet: a permissão é removida e a compilação falha se alguma biblioteca a tentar adicionar.
- Sem anúncios, sem contas, sem recolha de dados, sem cópias de segurança na nuvem.
- Só lê as suas músicas. Nunca as altera nem move, e só apaga um ficheiro quando você o pede em «Apagar do telemóvel» e confirma (primeiro na Ownloft e depois no sistema).

## Funcionalidades

| Área | O que inclui |
|---|---|
| Biblioteca | Músicas, álbuns, artistas e pastas lidos do MediaStore, com atualização automática |
| Atualizar a app | Botão no Início que abre a página do projeto no navegador para descarregar a versão nova (a app continua sem Internet) |
| Apagar do telemóvel | No menu de cada música ou selecionando várias (toque longo), com confirmação na Ownloft e confirmação do sistema; limpa também playlists, favoritos e fila |
| Adicionar músicas | Procurar ficheiros ou pastas inteiras no armazenamento do telemóvel com o seletor do sistema (sem copiar nem alterar nada, e sem precisar da permissão de áudio) |
| Pesquisa | Por título, artista, álbum e playlist, sem distinguir acentos nem maiúsculas |
| Playlists | Criar, renomear, descrever, apagar, adicionar, remover e reordenar músicas |
| Playlists personalizáveis | Imagem própria (capa e fundo desfocado), música que toca sempre primeiro, aleatório, repetir tudo, repetir uma, ordenação (manual, título, artista, data) |
| Reprodução | Segundo plano, notificação, ecrã bloqueado, Bluetooth; sem silêncio entre faixas (gapless) |
| Pausa automática | Ao desligar os auscultadores e durante chamadas (foco de áudio) |
| Controlo | Fila editável, aleatório, repetição, temporizador de sono, equalizador do sistema |
| Histórico | Favoritos, recentes e mais ouvidas (guardados só no telemóvel) |
| Retoma | Última música, posição e fila repostas ao abrir a app ou ao carregar em reproduzir num dispositivo Bluetooth |
| Interface | Tema escuro violeta; Início, Pesquisa, Biblioteca e Criar, com menu lateral; mini leitor e leitor com a cor da capa; português (PT) e inglês |
| Widget | Leitor 4x2 no ecrã principal: capa, anterior, reproduzir ou pausar, seguinte e favorito |
| Estatísticas | Músicas e artistas mais ouvidos nos últimos 12 meses (calculados no telemóvel) |

## Tecnologia

Kotlin, Jetpack Compose, Material 3, Media3 (ExoPlayer e MediaSessionService), Room e DataStore. minSdk 26 (Android 8.0), targetSdk 36.

## Instalar

1. No separador **Actions** do repositório, abra a execução mais recente com sucesso.
2. Descarregue o artefacto `ownloft-debug-apk` (ficheiro zip com `app-debug.apk`).
3. Copie o APK para o telemóvel, permita a instalação de aplicações desta origem e instale.

O artefacto `ownloft-release-apk` é a versão otimizada.

### Chave de assinatura fixa

Para uma versão nova instalar por cima da anterior, crie no GitHub (Settings > Secrets and variables > Actions) os segredos `OWNLOFT_KEYSTORE_BASE64` (ficheiro PKCS12 em base64, com o alias `ownloft`) e `OWNLOFT_KEYSTORE_PASSWORD`. A chave nunca deve ser guardada no repositório. Sem os segredos, cada compilação usa uma chave de depuração diferente.

## Testar em modo de avião

1. Ative o modo de avião e abra a Ownloft; aceite a permissão de acesso às músicas (ou escolha "Escolher ficheiros ou pastas em vez disso").
   Se faltar alguma música, use **Biblioteca > Músicas > Ficheiros / Pasta** para a procurar no armazenamento.
2. Confirme que as músicas, álbuns, artistas e pastas aparecem.
3. Toque numa música, bloqueie o ecrã e use os controlos do ecrã bloqueado e da notificação.
4. Reproduza um álbum gravado sem pausas (por exemplo, um álbum ao vivo) e confirme que não há silêncio entre faixas.
5. Desligue os auscultadores: a música pausa. Receba uma chamada: a música pausa.
6. Crie uma playlist, escolha uma imagem, fixe a música inicial, ative "Repetir uma" e reproduza.
7. Feche a app nas recentes, volte a abrir: a última música e posição são repostas.

## Compilar

Requer JDK 17 e Android SDK (platform 36).

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

## Privacidade

Nenhuma ligação de rede, nenhuma telemetria. Playlists, favoritos e histórico ficam apenas no telemóvel. As imagens escolhidas para as playlists são copiadas (reduzidas) para a pasta privada da app; o original não é alterado.

## Licença

[MIT](LICENSE)

---

## English

Music player for Android that works **100% offline** with the audio files stored on your phone.

- No Internet permission: it is removed, and the build fails if any library tries to add it.
- No ads, no accounts, no data collection, no cloud backup.
- Your music is only read. It is never changed or moved, and a file is deleted only when you ask with “Delete from phone” and confirm (first in Ownloft, then in the system dialog).

### Features

| Area | Included |
|---|---|
| Library | Songs, albums, artists and folders from MediaStore, refreshed automatically |
| Update the app | Button on Home that opens the project page in the browser to download the new version (the app itself stays offline) |
| Delete from phone | In each song's menu or by selecting several (long press), with a confirmation in Ownloft and the system's own confirmation; also cleans playlists, favourites and the queue |
| Add music | Browse files or whole folders in the phone storage with the system picker (nothing is copied or changed, and the audio permission is not required) |
| Search | By title, artist, album and playlist, ignoring accents and case |
| Playlists | Create, rename, describe, delete, add, remove and reorder songs |
| Customisable playlists | Own image (cover and blurred background), song that always plays first, shuffle, repeat all, repeat one, sort order (manual, title, artist, date) |
| Playback | Background, notification, lock screen, Bluetooth; gapless |
| Auto pause | When headphones are unplugged and during calls (audio focus) |
| Control | Editable queue, shuffle, repeat, sleep timer, system equaliser |
| History | Favourites, recent and most played (stored on the phone only) |
| Resume | Last song, position and queue restored when the app opens or when play is pressed on a Bluetooth device |
| Interface | Violet dark theme; Home, Search, Library and Create, plus a side menu; mini player and player tinted by the artwork; Portuguese and English |
| Widget | 4x2 home screen player: artwork, previous, play or pause, next and favourite |
| Stats | Most played songs and artists of the last 12 months (computed on the phone) |

### Install

Open the latest successful run in the **Actions** tab, download the `ownloft-debug-apk` artifact and install `app-debug.apk` on your phone.

To let new versions install over old ones, add the repository secrets `OWNLOFT_KEYSTORE_BASE64` (base64 PKCS12 file, alias `ownloft`) and `OWNLOFT_KEYSTORE_PASSWORD`.

### Build

Requires JDK 17 and the Android SDK (platform 36).

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

### License

[MIT](LICENSE)
