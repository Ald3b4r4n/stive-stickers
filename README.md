<div align="center">

<img src="docs/assets/icon.svg" width="120" alt="Stive Stickers" />

# Stive Stickers

**Crie figurinhas para o WhatsApp — paradas, animadas e a partir de GIFs — com recorte por IA, texto e borda. Sem anúncios.**
**Make WhatsApp stickers — still, animated and from GIFs — with AI cutout, text and outlines. No ads.**

[![Release](https://img.shields.io/github/v/release/Ald3b4r4n/stive-stickers?style=for-the-badge&color=7C3AED)](https://github.com/Ald3b4r4n/stive-stickers/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Ald3b4r4n/stive-stickers/total?style=for-the-badge&color=DB2777)](https://github.com/Ald3b4r4n/stive-stickers/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-F97316?style=for-the-badge)](LICENSE)

[🇧🇷 Português](#-português) · [🇺🇸 English](#-english)

### [⬇️ Baixar o APK / Download APK](https://github.com/Ald3b4r4n/stive-stickers/releases/latest)

</div>

---

## 🇧🇷 Português

### Sobre

O **Stive Stickers** é um app Android nativo, de código aberto, para criar pacotes de figurinhas e enviá-los direto para o **WhatsApp** e o **WhatsApp Business**. Ele tem as funções essenciais dos apps de figurinhas mais populares, como remoção de fundo com IA, recorte manual, texto e borda, sem anúncios, sem rastreamento e com só o mínimo de permissões.

### Funcionalidades

- 🤖 **Remover fundo com IA**: o recorte automático roda no próprio aparelho (Google ML Kit Subject Segmentation).
- ✂️ **Recorte manual**: Laço (contorne com o dedo), Borracha com tamanho ajustável, Círculo e Quadrado, com **desfazer**.
- 🖐️ **Gestos**: arraste, aproxime e gire a imagem e o texto com dois dedos.
- 🔤 **Texto**: 8 cores, tamanho ajustável e contorno automático para ficar legível em qualquer fundo.
- ⚪ **Borda estilo figurinha**: branca ou colorida, com espessura ajustável.
- 😀 **Emojis por figurinha**, usados pela busca de figurinhas do WhatsApp.
- 🎞️ **Figurinhas animadas** a partir de vídeo, GIF ou WebP animado: trecho de até 10 s, enquadramento, 6/10/15 quadros por segundo e remoção de fundo com IA em cada quadro. O arquivo é compactado automaticamente para o limite de 500 KB do WhatsApp.
- 🔎 **Navegador interno de GIFs**: pesquise no Tenor, GIPHY ou Google Imagens e transforme o GIF em figurinha com um toque.
- 🔊 **Figurinha com som**: prepara o vídeo (até 10 s, quadrado 512×512, com áudio) para o criador de figurinhas do próprio WhatsApp. Veja a [observação abaixo](#figurinhas-com-som).
- 📦 **Pacotes** estáticos ou animados, de 3 a 30 figurinhas, com ícone gerado automaticamente (dá para escolher outro).
- ✅ **Envio para WhatsApp e WhatsApp Business**, com aviso quando o pacote já foi adicionado.
- 📤 **Compartilhar** figurinhas soltas e **receber imagens, vídeos e GIFs** pelo menu "Compartilhar" de outros apps.
- 🔄 **Verificação de atualizações** pelo GitHub Releases, com histórico de novidades no app.
- 🌗 **Tema claro e escuro** e **layout responsivo** para celulares, dobráveis e tablets.
- 🌍 Interface em **Português (Brasil)** e **Inglês**.

### Instalação

1. Baixe o arquivo `StiveStickers-vX.Y.Z.apk` na [última release](https://github.com/Ald3b4r4n/stive-stickers/releases/latest).
2. Abra o arquivo no celular e permita "instalar apps desconhecidos" quando o Android pedir.
3. Requisitos: **Android 8.0 (API 26) ou superior**. O recorte por IA precisa do **Google Play Services**. O modelo é baixado automaticamente no primeiro uso.

> As releases são assinadas sempre com a mesma chave, então as novas versões instalam por cima das antigas sem perder seus pacotes.

### Como usar

1. Toque em **Novo pacote** e informe o nome e o autor.
2. Toque em **Nova figurinha** e escolha uma foto.
3. **Passo 1 – Recorte:** use *Remover fundo (IA)*, *Laço* ou *Borracha* e toque em **Próximo**.
4. **Passo 2 – Edição:** ajuste a posição, adicione texto, borda e emojis e toque em **Salvar figurinha**.
5. Com 3 figurinhas ou mais, toque em **Adicionar ao WhatsApp**.

**Figurinhas animadas:** crie um pacote do tipo **Animado**, toque em **Nova figurinha** e escolha *Vídeo ou GIF da galeria* ou *Buscar GIF na internet*. Ajuste o trecho, o enquadramento e o fundo e toque em **Gerar figurinha**.

**GIFs da internet:** na tela inicial, toque em **Buscar GIFs**, pesquise, toque em **Capturar GIFs** (ou segure sobre a imagem) e escolha o pacote animado.

#### Figurinhas com som

O WhatsApp só permite criar figurinhas com som **dentro do próprio WhatsApp**: o formato de importação de pacotes por apps externos não tem campo de áudio. Por isso, a opção **Figurinha com som** do Stive corta o vídeo (até 10 s), deixa quadrado 512×512 com o áudio e salva em *Galeria › Filmes › Stive Stickers*. Depois é só abrir uma conversa no WhatsApp, tocar em **Figurinhas › Criar** e escolher o vídeo.

### Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Kotlin 2.3 |
| UI | Jetpack Compose + Material 3 (tema próprio, claro/escuro) |
| IA | Google ML Kit Subject Segmentation (no aparelho) |
| Imagem | Android Canvas, WebP (≤ 100 KB, 512×512) e PNG para o ícone (96×96) |
| Animação | Muxer de WebP animado em Kotlin puro (VP8X/ANIM/ANMF), decodificador de GIF (`gifdecoder`), `MediaMetadataRetriever` |
| Vídeo | AndroidX Media3 Transformer (corte, recorte quadrado, H.264/AAC) |
| Navegador | `WebView` com captura de GIFs por JavaScript e download direto |
| Integração | `ContentProvider` com o contrato de figurinhas do WhatsApp |
| Build | Gradle 9.8 (wrapper), Android Gradle Plugin 9.2, R8 (minify + shrink) |

### Estrutura do projeto

```
app/src/main/java/br/com/arsoftwaredevelopment/stivestickers/
├── MainActivity.kt          # navegação e intent de compartilhamento
├── StiveApp.kt              # inicialização
├── data/                    # modelos e repositório (JSON + arquivos locais)
├── image/                   # IA, recorte, borda, renderização e codificação WebP
├── animated/                # WebP animado, leitura de vídeo/GIF e exportação com som
├── web/                     # download de mídia do navegador de GIFs
├── whatsapp/                # ContentProvider e integração com o WhatsApp
├── update/                  # verificação de versões no GitHub Releases
└── ui/                      # telas Compose: home, pack, editor, browser, about, theme
```

### Build pelo terminal (sem Android Studio)

Pré-requisitos: JDK 17+ e Android SDK (platform 37, build-tools 36). Crie um `local.properties` com `sdk.dir=...`.

```powershell
# APK de desenvolvimento
.\gradlew.bat assembleDebug

# Testes unitários
.\gradlew.bat testDebugUnitTest

# APK de release (assinado se existir keystore.properties; senão usa a chave de debug)
.\gradlew.bat assembleRelease
```

Os APKs ficam em `app/build/outputs/apk/`.

### Versionamento e releases

O projeto segue o **[SemVer](https://semver.org/lang/pt-BR/)**:

- A versão fica em [`version.properties`](version.properties) (`MAJOR.MINOR.PATCH`), e o `versionCode` é calculado como `MAJOR*10000 + MINOR*100 + PATCH`.
- As mudanças são registradas no [`CHANGELOG.md`](CHANGELOG.md), que também aparece no app em *Sobre → Novidades da versão*.
- O script [`scripts/release.ps1`](scripts/release.ps1) incrementa a versão, roda os testes, gera o APK assinado, cria a tag `vX.Y.Z` e publica a release no GitHub com o APK e o SHA-256:

```powershell
.\scripts\release.ps1 -Bump patch   # 1.0.0 -> 1.0.1
.\scripts\release.ps1 -Bump minor   # 1.0.1 -> 1.1.0
```

- No app, *Sobre → Verificar atualizações* compara a versão instalada com a última release publicada.

### Engenharia reversa

Os apps **Sticker.ly** e **Sticker Maker for WhatsApp** foram analisados estaticamente com o **REA**, só para entender o contrato de figurinhas do WhatsApp e as técnicas usadas. Nenhum código ou recurso deles foi copiado. Veja os detalhes em [`docs/REVERSE_ENGINEERING.md`](docs/REVERSE_ENGINEERING.md).

### Privacidade / Privacy

- Sem anúncios, sem analytics e sem contas.
- As fotos e os vídeos são processados **no aparelho** e não são enviados para servidores.
- O app só se conecta à internet para a consulta pública ao GitHub (*Verificar atualizações*) e, no **navegador de GIFs**, aos sites que você mesmo abrir. Os GIFs escolhidos são baixados só para o aparelho.
- Photos and videos are processed **on the device** and never uploaded. The app only goes online to check GitHub for updates and, in the **GIF browser**, to the sites you open yourself.

### Roadmap

- [x] Figurinhas animadas (GIF/vídeo → WebP animado) — v1.1
- [x] Navegador interno de GIFs — v1.1
- [ ] Fundos e adesivos decorativos
- [ ] Mais fontes para o texto
- [ ] Exportar e importar pacotes

### Desenvolvedor

<table>
<tr>
<td>

**Antônio Rafael**, Desenvolvedor Full Stack
🌐 [antoniorafael.com.br](https://www.antoniorafael.com.br/)

**AR Software Development**: software house premium para sistemas web, apps, automações e MVPs.
🏢 [arsoftwaredevelopment.com.br](https://www.arsoftwaredevelopment.com.br/)

</td>
</tr>
</table>

---

## 🇺🇸 English

### About

**Stive Stickers** is an open-source native Android app for creating sticker packs and sending them straight to **WhatsApp** and **WhatsApp Business**. It has the core features of the most popular sticker apps, such as AI background removal, manual cutout, text and outlines, with no ads, no tracking and only the minimum permissions.

### Features

- 🤖 **AI background removal** that runs on the device (Google ML Kit Subject Segmentation).
- ✂️ **Manual cutout**: Lasso (trace with your finger), adjustable Eraser, Circle and Square, with **undo**.
- 🖐️ **Gestures**: drag, pinch and rotate the image and text with two fingers.
- 🔤 **Text**: 8 colors, adjustable size and an automatic outline for readability on any background.
- ⚪ **Classic sticker outline**: white or colored, with adjustable width.
- 😀 **Per-sticker emojis**, used by WhatsApp sticker search.
- 🎞️ **Animated stickers** from a video, GIF or animated WebP: up to 10 s clip, framing, 6/10/15 fps and per-frame AI background removal. The file is compressed automatically to WhatsApp's 500 KB limit.
- 🔎 **Built-in GIF browser**: search Tenor, GIPHY or Google Images and turn a GIF into a sticker with one tap.
- 🔊 **Sticker with sound**: prepares a video (up to 10 s, square 512×512, with audio) for WhatsApp's own sticker maker. See the [note below](#stickers-with-sound).
- 📦 **Static or animated packs** of 3 to 30 stickers, with an auto-generated tray icon (you can pick another one).
- ✅ **Send to WhatsApp and WhatsApp Business**, with a notice when a pack is already added.
- 📤 **Share** single stickers and **receive images, videos and GIFs** from other apps' "Share" menu.
- 🔄 **Update checks** through GitHub Releases, with an in-app changelog.
- 🌗 **Light and dark themes** and a **responsive layout** for phones, foldables and tablets.
- 🌍 **Portuguese (Brazil)** and **English** UI.

### Install

1. Download `StiveStickers-vX.Y.Z.apk` from the [latest release](https://github.com/Ald3b4r4n/stive-stickers/releases/latest).
2. Open it on your phone and allow "install unknown apps" when Android asks.
3. Requirements: **Android 8.0 (API 26)+**. AI cutout needs **Google Play Services**. The model downloads automatically the first time you use it.

> Releases are always signed with the same key, so new versions install over old ones without losing your packs.

### How to use

1. Tap **New pack** and enter a name and author.
2. Tap **New sticker** and choose a photo.
3. **Step 1 – Cut out:** use *Remove background (AI)*, *Lasso* or *Eraser*, then tap **Next**.
4. **Step 2 – Edit:** adjust the position, add text, an outline and emojis, then tap **Save sticker**.
5. With 3 or more stickers, tap **Add to WhatsApp**.

**Animated stickers:** create a pack of type **Animated**, tap **New sticker** and pick *Video or GIF from gallery* or *Search the web for a GIF*. Adjust the clip, framing and background, then tap **Make sticker**.

**GIFs from the web:** on the home screen tap **Search GIFs**, search, tap **Grab GIFs** (or touch and hold the image) and choose an animated pack.

#### Stickers with sound

WhatsApp only lets you create stickers with sound **inside WhatsApp itself**: the pack import format that other apps use has no audio field. So Stive's **Sticker with sound** option trims the video (up to 10 s), makes it square 512×512 with the audio and saves it to *Gallery › Movies › Stive Stickers*. Then open a chat in WhatsApp, tap **Stickers › Create** and pick the video.

### Build from the terminal (no Android Studio)

Requirements: JDK 17+ and the Android SDK (platform 37, build-tools 36). Create `local.properties` with `sdk.dir=...`.

```powershell
.\gradlew.bat assembleDebug        # debug APK
.\gradlew.bat testDebugUnitTest    # unit tests
.\gradlew.bat assembleRelease      # release APK (signed when keystore.properties exists)
```

### Versioning & releases

- **SemVer** in [`version.properties`](version.properties). `versionCode = MAJOR*10000 + MINOR*100 + PATCH`.
- Changes are tracked in [`CHANGELOG.md`](CHANGELOG.md), which also appears in the app under *About → What's new*.
- [`scripts/release.ps1`](scripts/release.ps1) bumps the version, runs the tests, builds the signed APK, tags `vX.Y.Z` and publishes the GitHub release with the APK and its SHA-256.
- In the app, *About → Check for updates* compares the installed version with the latest release.

### Reverse engineering

**Sticker.ly** and **Sticker Maker for WhatsApp** were statically analyzed with **REA**, only to understand the WhatsApp sticker contract and the techniques used. No code or assets were copied. See [`docs/REVERSE_ENGINEERING.md`](docs/REVERSE_ENGINEERING.md).

### Developer

**Antônio Rafael**, Full Stack Developer ([antoniorafael.com.br](https://www.antoniorafael.com.br/))
**AR Software Development**, a premium software house for web systems, apps, automations and MVPs ([arsoftwaredevelopment.com.br](https://www.arsoftwaredevelopment.com.br/))

### License

[MIT](LICENSE) © 2026 Antônio Rafael — AR Software Development

<sub>WhatsApp is a trademark of WhatsApp LLC. Stive Stickers is an independent project, not affiliated with WhatsApp, Meta, Sticker.ly or Sticker Maker.</sub>
