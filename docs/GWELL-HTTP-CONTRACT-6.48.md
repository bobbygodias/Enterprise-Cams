# Gwell 6.48: contrato HTTP independente

Observação direta de classes10.dex do APK Yoosee 6.48 fornecido para o projeto, em HttpServiceFlowAdapter, HttpServiceAdapter e HttpInterface.

O corpo JSON de accountLogin contém loginMode, que recebe o mesmo nome do campo de identificação: email, userId ou mobile. Os três modos incluem pwd, uniqueId e loginRegion. O modo mobile inclui mobileArea. O adaptador constrói um mapa, passa a getRequestBody e invoca accountLoginFlow. As anotações da interface contêm POST /openapi/app/user/login/account, Content-Type e Accept application/json e x-iotvideo-anonymous: anonymous. A consulta deviceListFlow possui GET /openapi/app/user/device/listDevice, parâmetro lastDeviceId e Content-Type application/x-www-form-urlencoded.

GwellHttpContract representa exclusivamente esses campos e rotas, sem dependência do SDK, sem chaves de outros clientes, sem credenciais reais. A senha é recebida já na representação exigida pelo protocolo; a codificação exata, a identidade autorizada do cliente, os interceptadores de assinatura de requisição e a negociação de mídia não estão implementados neste contrato. O cursor é fornecido pelo chamador; o critério de término de paginação não foi determinado. O código ainda não substitui o adaptador SDK nem é um login funcional. Testes verificam somente o contrato local. Não instalar como release.
