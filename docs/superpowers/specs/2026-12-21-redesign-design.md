# Ownloft 2.0: novo design, navegação, logótipo e widget

## Contexto
O pedido é refazer o design e a navegação da Ownloft (leitor de música Android, sem Internet), inspirado nas fotografias do Spotify, mantendo o motor de reprodução. Não se compila neste ambiente: compilação, testes e lint correm no GitHub Actions.

## Decisões do utilizador
| Tema | Decisão |
|---|---|
| Âmbito | Design e navegação; motor mantido |
| Navegação | Como no Spotify: Início, Procurar, Biblioteca, Criar e menu lateral |
| Cor | Violeta; fundo quase preto; cor da capa no leitor, mini leitor e widget |
| Logótipo | Totalmente novo e marcante: um gira-discos |
| Widget | Um leitor largo 4x2 |
| Dados | Não há dados a perder; chave de assinatura fixa |

## Abordagens consideradas
1. **Escolhida:** primeiro o sistema visual (tema e componentes), depois ecrã a ecrã, com um APK por fase.
2. Reescrever toda a interface de uma vez: um único APK no fim, erros difíceis de isolar.
3. Mudar só cores e formas: não entrega a navegação pedida.

Widget em `RemoteViews` nativo, em vez de Jetpack Glance: o Glance acrescenta o WorkManager, com permissões e funcionamento de rede e arranque que a Ownloft não quer.

## Desenho (propostas minhas, corrigíveis)
- **Cores:** fundo `#0F0E13`, superfícies `#1B1922` e `#272432`, violeta `#9B6CFF`. Contraste a verificar.
- **Forma (das fotografias):** títulos grandes a negrito; chips em pílula; cartões com cantos de cerca de 8 dp; linhas de biblioteca com capa de 56 a 64 dp; navegação inferior sem fundo sólido (degradê). As fotografias não entram no repositório (têm nomes de pessoas).
- **Logótipo:** gira-discos visto de cima, com o braço a formar o ângulo de um sótão. Três variantes em imagem para escolha. Ícone adaptativo e monocromático.
- **Início:** chips (Tudo, Playlists, Álbuns); grelha 2x4 (Favoritos, playlists atualizadas, álbuns recentes); "Voltar a ouvir", "Mais ouvidas", "Álbuns"; botão "Misturar tudo"; estado vazio com importação.
- **Procurar:** campo grande claro; cartões coloridos (Músicas, Álbuns, Artistas, Pastas, Favoritos, Mais ouvidas); resultados como hoje.
- **Biblioteca:** chips Playlists, Álbuns, Artistas, Músicas, Pastas; ordenação; lista ou grelha; "Músicas favoritas" no topo; capas de playlist em mosaico 2x2 (sem álbuns repetidos nem faixas inexistentes).
- **Criar (painel inferior):** nova playlist, adicionar ficheiros, adicionar pasta.
- **Menu lateral:** estatísticas (reproduções dos últimos 12 meses, por música e artista), recentes, equalizador, atualizar biblioteca, definições (atualizar a app, versão, privacidade).
- **Mini leitor:** cartão flutuante com a cor da capa, favorito, reproduzir, progresso; deslizar muda de faixa (com ações de acessibilidade para anterior e seguinte).
- **Leitor (sem fotografia de referência):** degradê da cor da capa (a imagem da playlist prevalece), "A tocar da playlist", capa grande, título, favorito, adicionar à playlist, progresso, controlos, temporizador, equalizador, fila; deslizar para baixo fecha.
- **Widget:** capa, título, artista, anterior, reproduzir ou pausar, seguinte, favorito, fundo com a cor da capa.
- **Fora:** podcasts, audiolivros, concertos, publicidade, Premium, contas, mensagens.

## Preservar
Apagar do telemóvel (individual e múltiplo); importar ficheiros e pastas; remover importada sem apagar o ficheiro; atualizar a biblioteca; misturar tudo; reproduzir a seguir e adicionar à fila; todas as opções de playlist; fila editável; temporizador; equalizador; retoma; PT e EN; nenhuma permissão de rede.

## Execução por fases
**Instrução do utilizador: fazer tudo de uma só vez, sem pedir permissão, com as escolhas a meu critério.** Por isso não há pausas para validação: escolho a variante do logótipo, faço as fases seguidas, corrijo o CI até ficar verde e entrego um único APK final. Cada fase continua a ser um commit (trabalho longo, com consumo elevado de tokens).

A chave de assinatura é gerada aqui, fora do repositório, e entregue no fim com os passos para criar os segredos no GitHub (só o utilizador os pode criar). Até lá o CI usa a chave de depuração.

0. Guardar este documento em `docs/superpowers/specs/2026-12-21-redesign-design.md`; `ui-consistency:finding-patterns`, `ui-consistency:planning`, `superpowers:writing-plans`.
1. **Chave fixa e tema.**
   - Dou os passos para criar a chave (`keytool`) e os segredos no GitHub. Sem computador, posso gerá-la aqui e entregar-lhe o ficheiro (passa por esta sessão). Nunca entra no repositório. Sem segredos configurados não há APK para instalar por cima.
   - A mesma `signingConfig` em `debug` e `release` (`app/build.gradle.kts`), só se as variáveis não estiverem vazias; ficheiro descodificado para `$RUNNER_TEMP`.
   - `android.yml`: ajustar o nome `app-release-unsigned.apk` (muda quando assinado). `release.yml`: falhar se faltarem segredos; não publicar etiquetas antigas com chave efémera.
   - Novo tema: `ui/theme/Theme.kt`, `colors.xml`, `themes.xml`.
2. **Logótipo.** `ic_logo.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `docs/logo.svg`.
3. **Estrutura.** `ui/OwnloftRoot.kt` (separar em navegação, menu lateral, painel Criar), `ui/nav/Routes.kt`, `ui/MiniPlayer.kt`. Os seletores de ficheiros de `components/AddMusicActions.kt` passam a ser registados na raiz, para o resultado não se perder ao fechar o painel.
4. **Início e Procurar.** `HomeScreen.kt`, `SearchScreen.kt`, `components/Sections.kt`.
5. **Biblioteca, listas e playlist.** `LibraryScreen.kt`, `SongListScreen.kt`, `PlaylistScreen.kt`, `SongItem.kt`, `Artwork.kt`. Sem mudar o esquema: em `data/db/Daos.kt`, consultas novas (entradas para o mosaico, `updatedAt` em `PlaylistSummary`, contagens sem limite para estatísticas).
6. **Leitor e restantes.** `NowPlayingScreen.kt`, `QueueScreen.kt`, `EqualizerScreen.kt`, `PermissionScreen.kt`, `Dialogs.kt`, estatísticas e definições.
7. **Widget.** Pacote `widget/`, `res/layout/widget_player.xml`, `res/xml/player_widget_info.xml`, recetor no manifesto.
   - Reproduzir/pausar: botão multimédia para o serviço em primeiro plano.
   - Anterior, seguinte, favorito: recetor próprio (`goAsync` e `MediaController`), porque o `MediaButtonReceiver` ignora anterior e seguinte.
   - Em `playback/PlaybackService.kt`: gravar o estado também na mudança de faixa e atualizar o widget depois da gravação. Após reinício, mostrar "em pausa". Sem fila válida, o toque abre a app.
   - Reutiliza `SettingsStore.loadResume`, `ArtworkLoader`, `StatsRepository.toggleFavorite`.
8. **Fecho.** Versão 2.0.0 (`versionCode` 4), README, `docs/release-v2.0.0.md`, pull request em rascunho. Ramo: `claude/adoring-hopper-3r9f13`.

Textos novos em `values/strings.xml` e `values-en/strings.xml`.

## Riscos
- Widget com a app fechada: regras do Android para serviços em primeiro plano; só confirmável no telemóvel.
- Sem compilação local, os erros só aparecem no CI.
- Sem capturas automáticas: a aparência é validada por si no telemóvel.
- A primeira instalação com a chave fixa exige desinstalar a versão atual.

## Verificação
- CI: `assembleDebug assembleRelease testDebugUnitTest lintDebug` e controlo de permissões de rede.
- Testes novos (JVM): cor dominante da capa, grelha do Início, estatísticas, ordenação da biblioteca, consultas novas, estado do widget.
- `ui-consistency:verifying` por fase e revisão de código no fim.
- No telemóvel: roteiro do README; widget (app aberta, fechada, após reinício); instalar uma atualização por cima da anterior.

## Registo de execução
Este documento aprovado serve também de plano de implementação. Logótipo escolhido: variante em que o braço do gira-discos desenha o telhado de um sótão.
