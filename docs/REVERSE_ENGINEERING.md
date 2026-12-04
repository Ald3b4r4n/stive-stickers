# Engenharia reversa / Reverse engineering

> 🇧🇷 Este documento registra o que foi aprendido analisando estaticamente dois apps populares de figurinhas com o **REA** (Reverse Engineer Anything). O objetivo foi **interoperabilidade** (entender o contrato de figurinhas do WhatsApp e as técnicas usadas). **Nenhum código, imagem, marca ou recurso desses apps foi copiado** para o Stive Stickers. Os APKs analisados não fazem parte do repositório.
>
> 🇺🇸 This document records what was learned by statically analyzing two popular sticker apps with **REA**. The goal was **interoperability** (understanding the WhatsApp sticker contract and the techniques used). **No code, images, branding or resources from those apps were copied** into Stive Stickers. The analyzed APKs are not part of this repository.

## Alvos analisados / Analyzed targets

| App | Pacote / Package | Versão | minSdk / targetSdk | Classes | SHA-256 (APK base) |
|---|---|---|---|---|---|
| Sticker.ly – Sticker Maker | `com.snowcorp.stickerly.android` | 3.43.0 (1034300) | 26 / 37 | 56 020 | `fd5bfe22…c567d9` |
| Sticker Maker for WhatsApp | `stickerwhatsapp.com.stickers` | 923 | 24 / 34 | 12 235 | `ff2f3062…ab56b46` |

Ferramentas REA usadas: `inspect_android_package`, `inspect_android_class`, `inspect_android_method`, `search_android_classes` (motor JADX headless 0.7.1). Análise **somente estática**; os APKs nunca foram executados.

## Achados / Findings

### 1. Contrato do ContentProvider do WhatsApp (observado)

Ambos os apps expõem um `ContentProvider` exportado com autoridade `<pacote>.stickercontentprovider`:

- Sticker Maker: `stickerwhatsapp.com.stickers.Sp` — Evidence `ev_ef16b494…`
- Sticker.ly: `com.snowcorp.stickerly.android.main.StickerContentProvider` — Evidence `ev_b7ad6273…`

Colunas de metadados do pacote, idênticas nos dois apps (Evidence `ev_a13e97fe…`):

```
sticker_pack_identifier, sticker_pack_name, sticker_pack_publisher, sticker_pack_icon,
android_play_store_link, ios_app_download_link, sticker_pack_publisher_email,
sticker_pack_publisher_website, sticker_pack_privacy_policy_website,
sticker_pack_license_agreement_website, image_data_version,
whatsapp_will_not_cache_stickers, animated_sticker_pack
```

Colunas das figurinhas (Evidence `ev_6f0c4da6…`): `sticker_file_name`, `sticker_emoji` (emojis unidos por vírgula).

➡️ **Aplicado no Stive Stickers:** [`StickerContentProvider.kt`](../app/src/main/java/br/com/arsoftwaredevelopment/stivestickers/whatsapp/StickerContentProvider.kt) implementa exatamente essas colunas, com as rotas `metadata`, `metadata/<id>`, `stickers/<id>` e `stickers_asset/<id>/<arquivo>`.

### 2. `image_data_version` como invalidador de cache (observado)

O Sticker Maker calcula `image_data_version` a partir de um contador persistido (`"idv" + 100`). O WhatsApp só baixa novamente as imagens quando esse valor muda.

➡️ **Aplicado:** cada pacote guarda seu próprio `imageDataVersion`, incrementado em toda alteração (nova figurinha, exclusão, troca de ícone, renomear). O ícone também muda de nome (`tray_<versão>.png`) para forçar a atualização.

### 3. Pacotes com menos de 3 figurinhas (observado → decisão de design diferente)

O Sticker.ly completa pacotes com menos de 3 figurinhas usando um item de preenchimento (`_0702empty0203sticker7467_`) e envia a lista de emojis vazia.

➡️ **Decisão:** o Stive Stickers **não** cria figurinhas "fantasmas". O botão "Adicionar ao WhatsApp" só é liberado a partir de 3 figurinhas, com uma barra de progresso explicando o motivo. Os emojis são opcionais, mas o editor sugere 😀 por padrão para melhorar a busca no WhatsApp.

### 4. Remoção de fundo com IA no aparelho (observado)

Os dois APKs incluem `play-services-mlkit-subject-segmentation.properties`, ou seja, usam o **ML Kit Subject Segmentation** do Google Play Services. O Sticker Maker também traz o modelo `selfiesegmentation_mlkit-256x256` e a tela `com.github.gabrielbb.cutout.CutOutActivity` (borracha/recorte manual).

➡️ **Aplicado:** [`BackgroundRemover.kt`](../app/src/main/java/br/com/arsoftwaredevelopment/stivestickers/image/BackgroundRemover.kt) usa o mesmo ML Kit (download do modelo sob demanda via `ModuleInstall`) e o editor oferece Laço e Borracha implementados do zero.

### 5. Recursos dos apps de referência (observado no manifest)

| Recurso | Sticker Maker | Sticker.ly | Stive Stickers 1.2 |
|---|---|---|---|
| Recorte com IA | ✅ ML Kit | ✅ ML Kit | ✅ ML Kit (Play Services) + modelo offline embutido |
| Recorte manual | ✅ (`CutOutActivity`, `CropImageActivity`) | ✅ | ✅ Laço, Borracha, Círculo, Quadrado |
| Texto | ✅ (`TextActivity`) | ✅ | ✅ |
| Fundos/decoração | ✅ (`BackgroundActivity`, `DecorActivity`) | ✅ | ➖ (planejado) |
| GIF/animadas | ✅ (Tenor, `libwebpmux`) | ✅ | ✅ vídeo/GIF → WebP animado (muxer próprio em Kotlin) e navegador interno (Tenor, GIPHY, Google) |
| Receber imagem via "Compartilhar" | ✅ (`ACTION_SEND`) | ✅ | ✅ imagens, vídeos e GIFs |
| Anúncios / rastreamento | ⚠️ Firebase/Google Analytics, AD_ID, AdServices | ⚠️ vários SDKs de anúncio, Adjust, AD_ID | ✅ **nenhum** |
| Permissões declaradas (`uses-permission`) | 17 | 25 | **7**: `INTERNET` (atualizações e navegador de GIFs), `REQUEST_INSTALL_PACKAGES` (instalar a atualização baixada), `ACCESS_NETWORK_STATE` e `WAKE_LOCK` (bibliotecas Google/Media3), a permissão interna `DYNAMIC_RECEIVER_NOT_EXPORTED` do AndroidX e `WRITE`/`READ_EXTERNAL_STORAGE` só até o Android 9 (salvar o vídeo na galeria) |

### 6. WhatsApp e WhatsApp Business

O Sticker.ly possui `base.whatsapp.WhatsAppSelectorReceiver` e `WhatsAppPackValidator`, indicando escolha entre WhatsApp e WhatsApp Business e validação antes do envio.

➡️ **Aplicado:** [`WhatsAppHelper.kt`](../app/src/main/java/br/com/arsoftwaredevelopment/stivestickers/whatsapp/WhatsAppHelper.kt) detecta `com.whatsapp` e `com.whatsapp.w4b`, pergunta qual usar quando os dois existem e consulta o provider público `sticker_whitelist_check` para saber se o pacote já foi adicionado.

## Limites desta análise / Limitations

- Análise estática apenas; nenhum comportamento em tempo de execução foi observado.
- As assinaturas dos APKs não foram verificadas.
- Código ofuscado (R8) não foi reconstruído além dos métodos citados.
