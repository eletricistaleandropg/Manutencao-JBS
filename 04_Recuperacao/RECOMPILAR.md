# Recuperação da versão 2.3

- Pacote Android: br.com.manutencaojbs.escala.offline
- versionName: 2.3
- versionCode: 20320
- Certificado SHA-256 original: c2e4722f8a3a7d05019cd9c3aed76740b31410be02fe0e79235c0f02c5b8c33d
- APK SHA-256 oficial: 05538d574faba18eb801725a415c36e6e1ef2cf076f00bc33727fa56d441f9b5
- Commit PWA oficial: c181e8aa382bcd3e97933d8ebd6f0cb91225e992
- Commit release APK: 263ded85bd64452914e9767ce856b05dc80730be
- Tag de atualização: apk-v2.3

O arquivo já compilado é o artefato oficial a instalar. Uma recompilação pode ter bytes diferentes sem alterar o funcionamento.
Para compilar: extraia o ZIP de fonte, instale Java 17, SDK Android API 35, build-tools Android 15, ECJ, zip/unzip; execute build.sh e sign.sh. A chave original é necessária para assinar atualizações e está no backup privado. Não publique a chave nem sua senha.
Testes: node test_node.cjs; node test_pwa.cjs. A simulação não substitui teste físico.
Para restaurar PWA: use os seis arquivos da pasta 03_PWA na raiz publicada do repositório, mantendo domínio e escopo. O serviço de atualização usa o service worker e o catálogo de releases.
