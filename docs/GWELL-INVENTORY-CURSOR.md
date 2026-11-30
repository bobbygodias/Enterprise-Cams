# Yoosee 6.48: cursor inicial de inventário

Inspeção direta nesta etapa: base.apk/classes10.dex, HttpServiceFlowAdapter.<init>(String), instruções const-string "0" e iput-object em lastDeviceId; deviceList() lê o mesmo campo e chama HttpInterface.deviceListFlow(String). O código independente passa lastDeviceId=0 quando não há cursor explícito, inclusive para a assinatura da query.

DeviceList.DataBean expõe count, pattern e deviceList. A varredura dos adaptadores Flow e callback não revelou atualização do cursor após a resposta. Portanto não foi estabelecido que count seja o total geral ou que exista outra página: não implementar paginação especulativa. Testes de contrato e fluxo sintético atualizados. Não altera dispositivos, contas ou assinaturas. Sem configuração aceita e transporte de vídeo, não é um APK pronto para entrega.
