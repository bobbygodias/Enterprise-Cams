# Enterprise Cams

Projeto Android open source para organizar acessos a câmeras e evoluir para integrações próprias com diferentes fabricantes. O app não depende de loja de aplicativos, não distribui instaladores de fabricantes e não tenta contornar as regras de autenticação dos fornecedores.

## Estado atual

- Cadastro local de câmeras por nome e local, com busca, favoritos e backup JSON.
- Identificação offline dos aplicativos conhecidos por nome, pacote, QR ou alguns esquemas já estudados. QR desconhecido não é aberto automaticamente nem usado para adivinhar o fabricante.
- Abertura do aplicativo de câmera quando ele já está instalado. Para obter aplicativos ausentes, consulte os canais oficiais indicados pelo fabricante e o manual da câmera; o Enterprise Cams não encaminha para lojas nem baixa APKs.
- A abertura do app do fabricante não comprova integração de vídeo por câmera. Veja `docs/INTEGRACOES.md` para o estado e as limitações verificáveis.

## Compilar e testar

Requisitos: JDK 17, Android SDK 35 e Gradle 8.11.1.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
./gradlew :app:assembleRelease
```

A compilação release ainda não é um pacote de distribuição final. Nenhuma chave privada de assinatura deve ser versionada.

## Documentação

- [Integrações e limitações](docs/INTEGRACOES.md)
- [Análise técnica dos aplicativos recebidos](docs/ANALISE-APKS.md)
- [Escopo e evolução](docs/ESCOPO.md)
- [Privacidade](docs/PRIVACIDADE.md)
- [Licença CC0 1.0](LICENSE)
