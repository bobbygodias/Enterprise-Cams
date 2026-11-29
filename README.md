# Enterprise Cams

Projeto Android open source para organizar acessos a câmeras e evoluir para integrações próprias com diferentes fabricantes. O app não depende de loja de aplicativos, não distribui instaladores de fabricantes e não tenta contornar as regras de autenticação dos fornecedores.

## Estado atual

- Cadastro local de câmeras por nome e local, com busca, favoritos e backup JSON.
- Identificação offline dos aplicativos conhecidos por nome, pacote, QR ou alguns esquemas já estudados. QR desconhecido não é aberto automaticamente nem usado para adivinhar o fabricante.
- Sem abertura de aplicativos externos, loja ou download de APKs de terceiros.
- Yoosee/Gwell: o inventário retornado pela conta autenticada aparece no painel; tocar em uma câmera seleciona seu ID no player do SDK. A sessão permanece em memória ao fechar o diálogo de conta; logout limpa a sessão. Requer SDK e configuração de cliente compatíveis, não incluídos no build público.
- Hilevel/Closeli: contrato de login modelado, mas integração de autenticação, inventário e player não implementada. Não há beta funcional das duas nuvens.
- O manifesto aponta diretamente para o recurso de identidade existente `enterprise_badge`, sem criar outro logotipo.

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
