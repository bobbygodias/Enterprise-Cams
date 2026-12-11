# Inventário estático dos APKs fornecidos — 10/12/2026

## Origem
Os dois arquivos abaixo foram recuperados da Biblioteca do projeto, **não** redistribuídos, importados como dependências nem enviados ao repositório. Esta auditoria usa ZIP/DEX e hash SHA-256, sem extrair segredos ou presumir licença de reutilização.

| Aplicativo | Arquivo | Tamanho | SHA-256 |
|---|---|---:|---|
| Yoosee | `yoosee-6-32-3.apk` | 230.073.103 bytes | `3b8021b351df0dea14827d71e66c1fb5a0f631f7cdfb70a597505e3600ef5d98` |
| Hilevel | `com_sotaviz_hilevelen63a73095a2b5e5d4a1de713ec73dd6bf_v1.20260805.295.apk` | 195.086.243 bytes | `6db517c4398cf906ada31653931316d6ee721f5252f6565255280aad862a5bb4` |

## Peças dos SDKs presentes

**Yoosee 6.32.3:** 20 arquivos `classes*.dex`, 76 bibliotecas arm64; descritores identificados: `com.tencentcs.iotvideo.accountmgr.AccountMgr`, `HttpService`, `com.jwkj.iotvideo.init.IoTVideoInitializer`, `LivePlayer` e `com.gw.player.render.GwVideoView`. Bibliotecas nativas relevantes incluem `libiotvideomulti.so`, `libp2pav.so`, `libgwplayer.so`, `libgwmediaplayer.so`.

**Hilevel 1.20260805.295:** 9 arquivos `classes*.dex`, 75 bibliotecas arm64; referências a `CLSDK`, `CLXSDK`, `/core/v1/auth/login`, `/lecam/service/device/...` e `/lookup/v6/getRelayIPList`. Bibliotecas nativas relevantes: `libclP2P.so`, `libP2PWrapper.so`, `libmv3_rtplayer.so` e `libmv3_playerbase.so`.

Isso comprova **presença de código SDK nos APKs originais**, não que esses módulos já sejam AARs/JARs instaláveis em outro projeto, nem que aceitem identificador de aplicativo/assinatura do Enterprise Cams.

## Atenção às versões
O código já investigado no repositório toma como referência Yoosee 6.48 e Hilevel 1.20261113.459, **mais recentes** que os dois APKs da Biblioteca. Interfaces e contratos podem variar. Não presumir equivalência binária.

## Verificação necessária para integração funcional
1. Definir fronteiras dos módulos de conta, rede, mídia e dependências nativas em cada pacote; comparar assinaturas de métodos e contratos com as versões referenciadas no código Kotlin.
2. Separar classes e bibliotecas de plataforma da aplicação hospedeira, identificar dependências, recursos Android, metadados de inicialização e ABI, respeitando distribuição/licenças.
3. Distinguir autenticação do **usuário** da **identidade do cliente de aplicativo**. Tokens de sessão surgem após login válido; a disponibilidade de DEX por si só não prova que o servidor aceite um cliente reempacotado.
4. Integrar os módulos de forma que a interface, os dois inventários e os dois players trabalhem sob um único APK. Não fazer fallback invisível para aplicativos externos ou vídeo demonstrativo.
5. Validar em Android físico com **contas próprias** de ambos os fabricantes, sem copiar segredos de terceiros para um repositório público. Não modificar assinaturas, câmeras nem serviços pagos.

**Situação nesta data:** fontes binárias localizadas e estrutura verificada; a integração real ainda não foi executada. O APK público atual não contém SDKs de mídia incorporados nem configuração autorizada. Não anunciar build como pronta.
