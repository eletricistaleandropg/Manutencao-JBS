# Escala JBS — Backup Android 2.1

Backup do APK Android independente (versão 2.1, versionCode 20100), separado do PWA publicado. Este backup não constitui uma release pública no catálogo do atualizador; publicar uma release estável é uma etapa distinta.

## Arquivos
- [APK assinado](arquivos/Escala%20JBS.apk): arquivo de instalação e compartilhamento.
- [ZIP de instalação](arquivos/Escala_JBS_2.1_Instalacao.zip): contém o mesmo APK, para download alternativo.
- [Código-fonte completo em ZIP](arquivos/Codigo_Fonte_Escala_JBS_2.1_Android.zip): cópia da entrega original, incluindo testes e evidências.
- [Código-fonte navegável](codigo-fonte/): mesmos arquivos do ZIP, mais o fonte histórico da instrumentação Android em `native_test/` (não é APK de distribuição).
- [SHA256SUMS.txt](SHA256SUMS.txt): integridade dos três arquivos de distribuição/backup.

## Recuperação e manutenção
O pacote da aplicação é `br.com.manutencaojbs.escala.offline`. O APK existente é assinado e pode ser reinstalado por cima da instalação anterior compatível. Não desinstale para atualizar. Configurações persistem no armazenamento privado do aplicativo.

O certificado de assinatura SHA-256 é:
`c2e4722f8a3a7d05019cd9c3aed76740b31410be02fe0e79235c0f02c5b8c33d`

A **chave privada e a senha não fazem parte deste repositório**. O proprietário deve guardar o backup privado da chave em local seguro e manter outra cópia privada de recuperação. Sem a chave original, o Android não aceitará futuras atualizações sobre as instalações existentes.

Para recompilar e assinar, veja [README-APK.md](codigo-fonte/README-APK.md), seção **Atualização Android 2.1**. São necessários os componentes da SDK e o compilador indicados nesse documento; não estão incluídos no ZIP. Use a chave privada original, aumente versionCode e versionName, repita os testes e verifique a assinatura antes da distribuição.

Para oferecer novas versões no verificador, crie uma release estável com tag `apk-2.2` (ou a versão correspondente) e anexe um único APK universal assinado com a chave original. O aplicativo não confunde releases PWA e APK. O usuário confirma a instalação no Android. Não faça publicação de teste como release estável.

## Testes da versão 2.1
100 verificações de interface, calendário e persistência simulada em Chromium, e 26 verificações JVM do catálogo de releases, todas aprovadas. Assinatura e estrutura do APK verificadas. Evidências em [codigo-fonte/evidence](codigo-fonte/evidence/). O envio pelo WhatsApp e a atualização real de uma release futura ainda precisam ser validados em um celular físico.

Nenhuma alteração foi feita no PWA ou na branch principal por este backup.
