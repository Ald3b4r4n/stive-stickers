# Changelog

Todas as mudanças relevantes do Stive Stickers são registradas aqui.
O projeto segue o [Versionamento Semântico](https://semver.org/lang/pt-BR/) e o formato [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/).

## [1.10.0] - 2026-12-14

### Adicionado
- **Seção Figurinhas com som**, aberta pela tela inicial: reúne as figurinhas com som de todos os pacotes. Toque para ouvir e use o lápis para trocar ou remover o som.
- Na mesma seção, três jeitos de criar: **de um vídeo**, **de uma foto** (ao salvar, o app já pede o som) ou **numa figurinha pronta**.
- Selo de som também nos pacotes da tela inicial.

### Alterado
- **Sobre** completo: apresentação do desenvolvedor com foto, tecnologias, links, histórico de versões e licenças.

## [1.9.0] - 2026-12-14

### Adicionado
- **Som dentro do pacote**: o WhatsApp liberou sons em figurinhas de outros apps, e o Stive agora envia a figurinha já com o som. Cada figurinha pode ter um som de até 10 s, que toca quando alguém toca nela. Precisa do WhatsApp 2.26.48.10 ou mais novo.
- **Som do vídeo nas figurinhas animadas**: ligue *Com som* no editor e o som do trecho escolhido vai junto.
- **Som em qualquer figurinha, inclusive parada**: toque na figurinha do pacote e use *Escolher arquivo* (áudio ou vídeo) ou *Gravar* (microfone). Dá para escolher o trecho, ouvir, trocar e remover. O volume é nivelado sozinho.
- Figurinhas com som ganham um selo verde no pacote.
- Se o WhatsApp recusar o pacote por causa do som (há relatos com o WhatsApp Business), o app oferece enviar sem os sons, que continuam salvos.

### Alterado
- *Figurinha com som*, na tela inicial, agora cria a figurinha direto num pacote animado. O modo antigo, que só salva o vídeo na galeria, continua disponível na mesma tela.
- Nova permissão opcional de microfone, pedida só ao tocar em *Gravar*.

## [1.8.0] - 2026-12-09

### Adicionado
- **Novos formatos de balão**: além do balão comum e do pensamento, agora há **Oval**, **Quadrado** (bom para narrador), **Grito** (explosão com pontas e rabinho em zigue-zague), **Sussurro** (contorno tracejado) e **Tremido** (contorno ondulado). Cada formato aparece desenhado em miniatura, com as cores do texto, na seção *Formato do balão*. Todos mantêm o rabinho arrastável e as direções prontas.

## [1.7.0] - 2026-12-09

### Adicionado
- **Excluir uma ou várias figurinhas do pacote**: toque e segure uma figurinha (ou use o botão de seleção no topo) para entrar no modo de seleção, marque quantas quiser, use *Selecionar tudo* se precisar, e exclua de uma vez. O aviso de confirmação diz quando o pacote vai ficar com menos de 3 figurinhas (mínimo do WhatsApp).

### Alterado
- *Excluir pacote* foi para o menu ⋮ do topo, para não ser confundido com excluir figurinhas.

## [1.6.1] - 2026-12-09

### Alterado
- **Rabinho do balão em qualquer direção**: com o balão selecionado, arraste a bolinha amarela na ponta até quem está falando (por exemplo, a boca) — o rabinho estica e gira até lá, nos balões de fala e de pensamento. Também há atalhos de direção (↙ ↓ ↘ ← → ↖ ↑ ↗). A ponta fica presa no lugar escolhido mesmo quando o balão é movido.

## [1.6.0] - 2026-12-09

### Adicionado
- **Cortar a imagem** (figurinhas estáticas): nova ferramenta *Cortar* na etapa de recorte, com corte livre (arraste cantos e bordas ou mova o quadro) e formatos prontos 1:1, 4:3, 3:4, 16:9 e 9:16. Também gira a imagem 90°. O corte pode ser desfeito.
- **Vários textos e balões** na mesma figurinha (estática ou animada): *Novo texto* e *Novo balão*. Cada texto tem estilo (contorno, sombra, simples, caixa de texto, balão de fala, balão de pensamento), fonte (clássica, pesada, estreita, serifa, máquina, manuscrita, itálico), cor do texto, cor do contorno/sombra/caixa/balão, tamanho, giro e lado da ponta do balão. Textos longos quebram linha sozinhos.
- **Selecionar tocando**: toque num texto na figurinha para selecioná-lo e arraste, faça pinça ou gire com dois dedos; tocar fora dele ajusta a imagem. O X vermelho exclui o texto selecionado; também dá para duplicar.
- **Ajustes da imagem** por controles: tamanho (zoom), giro, centralizar, girar 90° e redefinir.
- **Início e fim do trecho direto na faixa** do mini player: alças amarelas para arrastar e botões *Início aqui* / *Fim aqui* na posição da agulha.

### Alterado
- O controle deslizante de trecho deu lugar às alças na faixa de miniaturas, e a prévia do editor animado ficou um pouco menor para sobrar espaço aos controles.

## [1.5.0] - 2026-12-09

### Adicionado
- **Mini player nas figurinhas animadas e com som**: o editor agora mostra o vídeo (ou GIF/WebP) num player com botão de play que repete em loop só o trecho escolhido, exatamente o que vai virar figurinha. Vídeos com áudio têm botão para ligar o som (ligado por padrão na figurinha com som).
- **Faixa de miniaturas do arquivo inteiro**, com o trecho que entra na figurinha destacado em amarelo e o resto escurecido. Tocar ou arrastar a faixa mostra qualquer ponto do vídeo, e o selo "Na figurinha"/"Fora do trecho" indica se aquele momento entra.
- Arrastar as pontas do trecho mostra no player o quadro exato da ponta.

## [1.4.0] - 2026-12-09

### Adicionado
- **Escolher direto no app de galeria do celular**: "Nova figurinha" agora abre um menu com *Foto da galeria*, *Vídeo da galeria* e *Arquivo do celular* (pacote estático) ou *Vídeo da galeria*, *Arquivo do celular* e *Buscar GIF na internet* (pacote animado). A galeria escolhida abre no próprio app de galeria do aparelho.
- **"Abrir com" e "Editar com" na galeria**: além de "Compartilhar", fotos e vídeos podem ser abertos no Stive Stickers direto pelo app de galeria ou pelo gerenciador de arquivos.
- Vídeos e GIFs compartilhados ou abertos podem ir para qualquer pacote: no animado viram figurinha animada; no estático, você escolhe o quadro.

## [1.3.1] - 2026-12-07

### Corrigido
- **Alguns MP4 não eram reconhecidos** ("Formato não suportado"), como os vídeos baixados do X/Twitter, que usam MP4 fragmentado. O app agora calcula a duração pelas faixas do arquivo e, se o Android ainda não conseguir ler os quadros, regrava o vídeo como MP4 comum antes de abrir.

## [1.3.0] - 2026-12-07

### Adicionado
- **Figurinha a partir de vídeo (MP4) em pacotes estáticos**: a galeria agora mostra fotos e vídeos. Ao escolher um vídeo, a tela "Escolha o quadro" deixa arrastar até o momento desejado, e o quadro segue para o editor (remover fundo, contorno, texto).
- **Abrir arquivos de qualquer pasta** (Downloads, WhatsApp, Drive…): botão de pasta nos editores e opção "Arquivo do celular" ao adicionar figurinha animada, aceitando MP4, GIF e WebP. Inclui os "GIFs" salvos do WhatsApp, que na verdade são MP4.

### Alterado
- **Figurinha com som** agora corta o vídeo em até 5 s, que é o máximo de som que o criador de figurinhas do WhatsApp aproveita (antes eram 10 s).

## [1.2.1] - 2026-12-04

### Corrigido
- **Remover fundo (IA) fechava o app.** A otimização do build de release (R8) apagava os construtores das peças do ML Kit que o Android cria por reflexão, e o recorte quebrava com `NullPointerException`. Era a mesma causa do "Baixando o modelo de IA…" infinito das versões anteriores. As regras de build agora preservam essas classes, e qualquer falha no modelo do Google passa direto para o recorte offline em vez de derrubar o app.

### Alterado
- Visual refinado: atalhos da tela inicial mais compactos, dica de como começar num pacote vazio e moldura com sombra em volta da foto no editor.
- Capturas de tela das telas principais geradas no PC (Robolectric + Roborazzi) para revisar o visual sem emulador.

## [1.2.0] - 2026-12-04

### Adicionado
- **Atualização pelo próprio app**: em *Sobre*, "Baixar e instalar" baixa a nova versão do GitHub com barra de progresso, confere o SHA-256, o pacote, a versão e a assinatura e abre o instalador do Android. Na primeira vez, o app leva à tela para permitir a instalação.
- Aviso de nova versão na tela inicial (verificação automática, no máximo a cada 6 horas).
- **Recorte offline embutido** (ML Kit Selfie Segmentation): quando o modelo do Google Play Services não baixa no aparelho, a remoção de fundo usa um modelo que já vem no APK, otimizado para pessoas.

### Corrigido
- **Remover fundo (IA)** ficava preso em "Baixando o modelo de IA…" em alguns aparelhos. Agora o download mostra o progresso real, desiste se ficar parado e cai no recorte offline. Também dá para cancelar.

### Alterado
- **Nova identidade visual**: estilo "álbum de figurinhas" com papel creme, contornos pretos grossos, sombras chapadas e cores lisas (amarelo-limão, menta, coral e azul), sem degradês.
- **Novo ícone**: figurinha branca piscando, com o canto descolando, sobre fundo amarelo-limão. Inclui ícone monocromático para os ícones temáticos do Android 13+.
- APK só para processadores ARM (todos os celulares) e com bibliotecas nativas compactadas, para um download menor.

## [1.1.0] - 2026-12-04

### Adicionado
- **Figurinhas animadas** a partir de vídeo, GIF ou WebP animado: escolha o trecho (até 10 s), o enquadramento (preencher ou caber inteiro) e os quadros por segundo (6, 10 ou 15).
- Remoção de fundo com IA em cada quadro da animação, com borda estilo figurinha, texto e emojis.
- Compactação automática para caber no limite do WhatsApp (500 KB): reduz a qualidade e, se preciso, a quantidade de quadros.
- **Pacotes animados**: ao criar um pacote, escolha entre estático e animado (o WhatsApp não mistura os dois tipos).
- **Navegador interno de GIFs**: pesquise no Tenor, GIPHY ou Google Imagens, toque em "Capturar GIFs" ou segure sobre uma imagem e transforme o GIF em figurinha.
- **Figurinha com som**: corta o vídeo em até 10 s, deixa quadrado (512×512) com o áudio e salva na galeria (Filmes › Stive Stickers), pronto para o criador de figurinhas do próprio WhatsApp.
- Receber vídeos e GIFs pelo menu "Compartilhar" do Android.

### Alterado
- Prévia animada das figurinhas na tela do pacote (Android 9 ou superior).
- Texto de privacidade atualizado para incluir vídeos e o navegador de GIFs.

## [1.0.0] - 2026-12-04

### Adicionado
- Criação de pacotes de figurinhas (nome e autor), com até 30 figurinhas por pacote.
- Editor em 2 passos: recorte e edição.
- Remoção de fundo automática com IA no próprio aparelho (ML Kit Subject Segmentation).
- Recorte manual com Laço, Borracha (com desfazer), Círculo e Quadrado.
- Ajuste de posição, zoom e rotação com gestos.
- Texto com cores, contorno automático e tamanho ajustável.
- Borda branca (ou colorida) estilo figurinha, com espessura ajustável.
- Emojis por figurinha (usados na busca do WhatsApp).
- Envio do pacote para WhatsApp e WhatsApp Business, com detecção de pacote já adicionado.
- Ícone do pacote gerado automaticamente, com opção de escolher outra figurinha.
- Compartilhar figurinhas individuais e receber imagens pelo menu "Compartilhar" do Android.
- Tela "Sobre" com informações do desenvolvedor e verificação de atualizações pelo GitHub Releases.
- Interface em Português (Brasil) e Inglês, tema claro e escuro e layout responsivo para celulares e tablets.
