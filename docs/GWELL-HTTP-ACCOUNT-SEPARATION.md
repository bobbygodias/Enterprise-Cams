# Gwell: separar conta e reprodução

Fonte: análise de classes10.dex de Yoosee 6.48: HttpServiceFlowAdapter.deviceList, userLogout e anotações HttpInterface.deviceListFlow e userLogoutFlow. A saída da conta utiliza POST /openapi/app/user/logout com JSON terminalId. A consulta utiliza GET /openapi/app/user/device/listDevice e parâmetro lastDeviceId.

O caminho HTTP, quando provisionado com registro autorizado, autentica, consulta o inventário e encerra a sessão sem carregar o SDK. Se houver SDK compatível, o adaptador associa a sessão para mídia. Sem SDK, o diálogo informa que vídeo ainda não está disponível e não habilita o botão de reprodução. Nenhuma configuração de aplicação real foi adicionada. O inventário ainda usa uma página; paginação integral não confirmada. Sem validação real, não é release funcional.
