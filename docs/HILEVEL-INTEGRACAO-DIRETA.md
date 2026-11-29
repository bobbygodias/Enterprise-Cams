# Hilevel / Closeli — contrato observado em 1.20261113.459

Fonte: APK base fornecido, classes9.dex, inspeção da tabela DEX e das instruções dos métodos; não apenas busca por strings. Não foram copiadas chaves ou identidade de outro aplicativo.

## Chamadas observadas
| Método | Caminho |
|---|---|
| Session.login (duas sobrecargas) | /core/v1/auth/login |
| Session.loginByToken | /oauth/accessToken |
| Option.getDeviceList | /lecam/service/device/deviceListApp |
| Option.getDeviceListAppV2 | /lecam/sigV2/device/deviceListApp/V2 |

O primeiro login recebe e-mail, representação de senha, login_type, countryCode e check_code opcional, além de client_id, device_id e device_name. O SDK calcula sig sobre o JSON antes de acrescentar o check_code opcional. A variante que recebe três strings no início usa o primeiro argumento como servidor, e os dois seguintes como e-mail e senha. A variante sem servidor consulta IDns.getCloudServer(). Os valores de login_type e a representação de senha ainda não foram validados com a conta real.

loginByToken usa client_id, access_token, device_id, loc e sig. Não é substituto do primeiro login. O inventário V2 usa accessKey, token, deviceIds e signature; a variante anterior usa useremail, oemcode, did, deviceid e settingCodes. Não presumir que os dois inventários sejam intercambiáveis.

CLSDK.init(Context,String,String,String,CLDNS.ServerEnv): boolean; CLSDK.enableAutoDns(CLXSDKInitCallback,int); CLSDK.getInstance(); CLSDK.changeCloudToken(String); CLSDK.logout(); CLCallback.onResponse(Object). Não fixar host de staging.

## Implementação e validação
O código HilevelLoginRequest modela o JSON do login observado e delega a assinatura à implementação autorizada do fabricante. Não implementa autenticação remota, algoritmo criptográfico ou transporte adivinhados. A função de assinatura não deve receber chaves extraídas do APK de terceiros. Não é possível declarar a integração funcional sem obter e validar a implementação de assinatura/transporte, os parâmetros de cliente e o player compatível.

O portal encontrado é https://open.closeli.cn/ (página dependente de JavaScript). Nenhuma compra ou conta criada. As clouds do fabricante devem continuar sendo utilizadas.
