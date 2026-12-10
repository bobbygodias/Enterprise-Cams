# Enterprise Cams

Aplicativo Android open source para reunir as câmeras e os serviços de nuvem de seus fabricantes numa interface independente. O objetivo é **ver vídeo e operar câmeras dentro do Enterprise Cams**, e não apenas iniciar outros aplicativos. Sem anúncios ou telemetria próprios nesta base.

## Estado verificável — dezembro de 2026

- **Painel local:** cadastro por câmera e local, busca, favoritos e exportação/importação em JSON. Leitura local de QR; não presume fabricante ou protocolo com base apenas num serial.
- **Yoosee/Gwell:** login e inventário via cliente HTTP independente quando houver registro autorizado; a reprodução interna depende de SDK de mídia compatível e configuração autorizada, **não incluídos no APK público**. O aplicativo não copia identidade de aplicativos de terceiros.
- **Hilevel/Closeli:** login HTTP, inventário da conta, busca de relay e implementação de tentativa de vídeo via TLS e decoder Android. **Não há demonstração verificada de vídeo com câmera real** nem configuração de cliente autorizada na build pública. A resposta HTTP Hilevel possui limite de 4 MiB antes do parse.
- **Sem dependência de aplicativos oficiais no fluxo do painel:** contas e serviços continuam sob autenticação dos respectivos fabricantes. Não são feitas alterações em câmeras, assinaturas ou cobranças.

**Situação:** projeto em desenvolvimento. Build e testes automatizados aprovados na `main` do commit `9ff654c` em 29/11/2026; isso **não** é prova de integração real nem constitui release funcional.

## Compilação e testes

Pré-requisitos: JDK 17, Android SDK 35 e Gradle 8.11.1.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
```

O APK `debug` usa assinatura de teste. A variante `release` compilada não é um pacote público final assinado de forma estável. Configurações de fabricantes devem permanecer fora do repositório e dos artefatos públicos.

## Para concluir o produto

Validar com contas e câmeras reais os conectores **Yoosee e Hilevel**, obter os registros autorizados necessários, verificar autenticidade TLS e vídeo, testar reconexão e operações compatíveis, e só então preparar um release assinado. Nenhum CI substitui essas verificações com hardware. Ver [checkpoint de 10/12/2026](docs/CONTINUIDADE-2026-12-10.md).

## Documentação

- [Escopo e critérios de aceitação](docs/ESCOPO.md)
- [Integrações e limitações](docs/INTEGRACOES.md)
- [Histórico técnico de APKs](docs/ANALISE-APKS.md)
- [Checkpoint de continuidade](docs/CONTINUIDADE-2026-12-10.md)
- [Instalação de teste](docs/INSTALL.md)
- [Privacidade](docs/PRIVACIDADE.md)
- [Licença CC0 1.0](LICENSE)

Projeto da Frota Estelar Libertária · Bobby Dias.
