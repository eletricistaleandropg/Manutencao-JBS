# Escala JBS 2.0 — Android independente

Candidato Android criado a partir do PWA aprovado, sem alterar o site publicado.
Origem: eletricistaleandropg/Manutencao-JBS (main); blob Git do index.html:
fd83fd1a22ccc361134fe7dd83319679704add47. Ícone: blob 274df43f69dca49380bc9a877508bbb6f874f002.

## Arquitetura
- HTML, CSS, ícone e lógica da escala preservados; `adapt.py` só adapta integração com Android.
- HTML empacotado no APK, WebView sem navegação remota nem armazenamento do navegador.
- SharedPreferences privadas do aplicativo para escala, referência, equipe, horários, nomes, cores e tema.
- Impressão Android / PDF e compartilhamento via Intent; mantém texto e link original do PWA.
- Busca atualizações na API de releases do repositório; somente versões oficiais com APK anexado são consideradas. Para publicar futura atualização, criar release com tag numérica (ex.: apk-2.1 ou v2.1) e anexar APK assinado pela mesma chave. O botão encaminha à página oficial de releases. Sem publicação, nenhum APK novo será encontrado.
- Pacote br.com.manutencaojbs.escala.offline, versão 2.0, Android 8+ (API 26), target SDK 35. Ícone original.
- A abertura de Android 12+ é controlada pelo sistema; fundo escuro e ícone transparente de transição, seguido da animação original.
- O PWA e o APK são instalações distintas: configure o APK uma vez. Limpar histórico ou cache do Chrome não apaga SharedPreferences. Limpar dados do próprio app, desinstalá-lo ou restaurar o telefone pode apagar as preferências. Atualizações compatíveis assinadas preservam os dados.

## Recompilar
Necessário Linux x86_64, Java 17 ou superior, Android SDK Platform 35, Android SDK Build Tools 35.0.0, Eclipse ECJ 3.38.0, Python 3, zip.
Aponte BT, ANDROID_JAR e ECJ para os respectivos executáveis/arquivos se não usar os caminhos padrão em `build.sh`.
1. `python3 adapt.py` (regera HTML empacotado a partir do original).
2. `./build.sh` (gera build/aligned.apk).
3. Assine usando os arquivos privados do backup da chave; NUNCA envie o arquivo da chave ou senha ao GitHub. O sign.sh usa senha e caminho informados por variáveis do ambiente.
4. Valide com apksigner verify --verbose --print-certs e zipalign -c -v 4.

## Testes
`test_web.py`: Playwright Chromium, 41 verificações de interface e regras de negócio, render de PDF e comparação pixel a pixel com o PWA original (a ponte nativa é simulada). Altere caminho do Chromium se necessário.
`native_test/`: fonte de instrumentação Android para executar no emulador/dispositivo com APK de testes assinado com a mesma chave. Não distribuir o APK de testes. Testes dependem do ambiente Android.

## Importante
A chave de assinatura privada foi gerada para esta nova variante independente e está no backup separado. Nunca compartilhar. Somente o APK deve ir ao grupo.

A versão final usa um domínio virtual interno `https://appassets.androidplatform.net/assets/index.html`: o HTML vem do arquivo local por interceptação, nenhuma página é baixada desse domínio. Se o mecanismo WebView do Android falhar, aparece uma tela com opção de reiniciar sem perder as preferências.

## Atualização Android 2.0.1
- Somente dois ajustes funcionais: redimensionar/permitir quebra dos nomes no calendário quando necessário e compartilhar o APK instalado pelo seletor nativo do Android.
- Mesma assinatura digital, mesmo pacote e chaves de preferências; versionCode 20001 e versionName 2.0.1. Instalação por cima de 2.0, sem desinstalar.
- `ApkShareProvider` expõe somente o APK instalado, leitura temporariamente concedida ao destinatário da ação de compartilhamento. Não compartilha dados pessoais ou preferências.
- PWA publicado não alterado: interface web continua compartilhando o link.
- 77 verificações Chromium aprovadas, incluindo calendários em 320, 360, 390, 412 e 480 px. Integração de envio ao WhatsApp ainda requer teste em Android físico.

## Atualização Android 2.0.2
- Corrige possível diferença de escala tipográfica entre Android WebView e PWA: zoom de texto do WebView explicitamente em 100%, com ajuste de tamanho de texto CSS em 100%.
- Os tamanhos definidos no PWA, layout, recursos visuais, regras de escala, armazenamento, ajuste de nomes e compartilhamento APK da versão 2.0.1 continuam iguais.
- Mesma chave, pacote e armazenamento; versionCode 20002, versionName 2.0.2. Instalar sobre a versão existente.
- 77 verificações Chromium aprovadas. Comparação tipográfica no Android físico ainda necessária.

## Atualização Android 2.1
- Guarda separadamente a última seleção do calendário (todas, N1, N2, D1 ou D2), inclusive nomes personalizados, sem alterar a equipe configurada. As instalações anteriores migram automaticamente preservando a equipe configurada. Salvar/restaurar configurações mantém o comportamento anterior.
- Compartilha o APK instalado com nome de apresentação `Escala JBS.apk`. O provedor continua somente leitura, com concessão temporária de acesso ao destinatário.
- Consulta automática ao abrir e manual no botão existente. O catálogo GitHub distingue releases APK estáveis de releases PWA; a ausência de APK publicado não é erro de rede. Uma versão mais recente apresenta aviso e link direto para download. O Android solicita confirmação da instalação; não há instalação silenciosa.
- Publicação futura: criar uma release estável pública no repositório eletricistaleandropg/Manutencao-JBS, com tag `apk-2.1` (nas próximas versões, `apk-2.2`, etc.), e anexar exatamente um APK universal assinado com a chave original. Não confundir com tags e publicação do PWA. Releases de teste/pré-lançamentos não são oferecidas. O GitHub pode normalizar os espaços do nome do anexo, sem prejuízo do download.
- Versão no aplicativo: 2.1; versionCode 20100. Mesmo pacote e certificado, preservando os dados instalando por cima, sem desinstalar. A chave de assinatura privada permanece fora do código-fonte.
- APK distribuído diretamente pelo WhatsApp; o ZIP de instalação é apenas alternativa para o download no ChatGPT caso o Android não abra o arquivo diretamente. Não precisa enviar ZIP aos colegas se o APK direto puder ser compartilhado. A confirmação de origem e instalação é controlada pelo Android.
- Testes: 100 verificações da interface em Chromium; 26 verificações JVM do catálogo de releases (incluindo resposta real do repositório). Comparação de pixels da abertura a 390×844 idêntica ao PWA; testes de nomes em 320, 360, 390, 412 e 480 px; validação do manifesto e da assinatura APK. Evidências em `evidence/`.
- Para repetir os testes da JVM, use a biblioteca de teste org.json (por exemplo, org.json:json:20240303) no classpath. A implementação Android utiliza o JSON nativo. O fixture de catálogo em evidence/releases-real.json reproduz o estado observado antes da publicação da primeira release APK.
- A entrega desta versão não altera nem publica o PWA e não publica uma release APK no GitHub. É necessário publicar o APK estável para disponibilizar downloads reais pelo atualizador. O teste de envio pelo WhatsApp em celular físico e a atualização real a partir de uma release posterior permanecem para validação no dispositivo.
