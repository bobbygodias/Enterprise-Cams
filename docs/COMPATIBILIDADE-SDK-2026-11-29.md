# Compatibilidade observada em 29/11/2026 — não é release

Fontes: os arquivos Yoosee_6.48.apks e Hilevel_1.20261113.459.apks fornecidos pelo usuário; inspeção direta das tabelas de métodos e instruções DEX. Nenhuma credencial, token de sessão, chave de assinatura ou código proprietário foi copiado para o repositório.

## Yoosee 6.48

- classes10.dex: AccountMgr.getHttpService() retorna HttpService, que expõe Kotlin Flow. O adaptador legado chamava HttpServiceBase com callback, incompatível com essa interface.
- emailLogin e userIdLogin recebem quatro strings; mobileLogin recebe cinco. A última é loginRegion, verificada no corpo de HttpServiceAdapter. O código passa a exigir configuração de região de login da distribuição compatível, sem presumir que seja igual à região de roteamento.
- classes9.dex: LivePlayer possui construtor (String, int, int). O construtor sintético Kotlin usa os defaults 0 e 18. GwPlayerImpl (classes7.dex) mantém play(long), setVideoView, stop e shutdown.
- O adaptador preserva a rota legada e seleciona a API Flow somente quando a distribuição de SDK disponibiliza a assinatura correspondente. Essa alteração é uma correção de compatibilidade estática, não teste de conta, inventário ou vídeo.

## Hilevel

- classes.dex: HeyZylaSDK.init(Context, String, String, String, String, ServerEnv), getInstance() retorna SDKProtocol.
- classes9.dex: CLSDK.init(Context, String, String, String, ServerEnv) verifica se os dois primeiros argumentos String estão vazios; não é prova de que sejam identificadores privados do usuário nem de que sua ausência seja aceita. Session.login usa IDns.getCloudServer(), client_id, device_id, device_name, email, password, login_type, countryCode, sig e check_code opcional. CloudLoginResult.getToken() é usado ao processar a resposta bem-sucedida. Inventário: Option.getDeviceList(CLCallback) e getDeviceListAppV2(List, CLCallback). CLXPlayerView.init recebe CameraInfoOrigin; não há prova de que bastaria passar uma string com ID da câmera.
- Não há distribuição de desenvolvimento Hilevel compatível no repositório, nem teste real de autenticação. Não declarar funcional.

A autenticação legítima continua sendo feita pelos fabricantes; suas assinaturas comerciais e vínculos existentes devem ser preservados. A presença de métodos dentro do APK não confirma acesso autorizado por um cliente independente, nem compatibilidade de um SDK público histórico com o serviço atual. Não usar identidade ou chaves de outro aplicativo como substituto. Nenhum login real, vídeo ou release foi produzido nesta sessão.
