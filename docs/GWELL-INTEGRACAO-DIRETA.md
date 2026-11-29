# Gwell/Yoosee: integração direta em desenvolvimento

O adaptador chama AccountMgr / HttpService (Flow) ou HttpServiceBase (callbacks) (userIdLogin, emailLogin, mobileLogin, deviceList) e IoTVideoInitializer / LivePlayer do SDK Gwell. Ele recebe token da resposta autenticada e abre o dispositivo retornado no inventário. Não inclui credencial oficial de outro aplicativo, launcher, endereço de vídeo manual ou ONVIF.

Para compilar com a distribuição de desenvolvedor compatível, mantenha o diretório privado fora do repositório. `-PenterpriseVendorDir=/caminho/privado`: `libs/` contém os AAR/JAR e dependências autorizados, `assets/enterprise-vendor/gwell.json` contém os metadados emitidos pelo fabricante (productId, appId, appName, appToken, appVersion, platform, language, region, versionFuncSupport, sdkInit e redirects aplicáveis). Não use segredos de servidor em um APK: o arquivo só pode conter identidade/configuração de cliente distribuível. Não publicar configurações ou binários sem autorização.

As interfaces analisadas correspondem aos materiais 6.32.3 e 6.48; a compatibilidade com SDK de distribuição e a rota de produção precisam de teste real. Os testes de JSON são sintéticos e não validam autenticação ou vídeo. Sem SDK e cadastro válidos, o build público não é beta funcional e não solicita senha. Hilevel permanece pendente. A interface de login está acessível pelo menu Conta Yoosee; os controles PTZ/áudio/gravações ainda não existem.

## Correção verificada no código 6.32.3
`AccountMgr.setPlatformInfo` recebe `(appName, appID, appToken)`, nessa ordem, conforme `PlatformData`. O adaptador antes trocava os dois primeiros valores. A correção inclui teste de regressão e validação de presença das classes de login e vídeo antes de solicitar credenciais. O SDK e cadastro de cliente continuam necessários; teste de conta real não realizado.

## Região e compatibilidade em 29/11/2026

O arquivo CountryCode.json do Yoosee 6.48 identifica Brasil como district BR, districtCode 55. O cliente deriva o país da configuração regional do Android quando não há configuração explícita loginRegion. Um override documentado do fornecedor continua possível, inclusive para contas registradas em outro país. O formato exato aceito pela API ainda exige teste autenticado. A presença de callbacks ou Flow e a disponibilidade do construtor de player são verificadas independentemente. Nenhuma localização precisa é coletada.
