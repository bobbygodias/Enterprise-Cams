# Estado da integração Closeli — 29/11/2026

A interface da conta Hilevel integra login, inventário e visualização dos quadros JPEG devolvidos pelo relay autenticado. Não utiliza MP4 local, URL manual, serviço intermediário nem aplicativo de fabricante. O protocolo é baseado nos contratos observados em selfeky/closeli e radzki/CloseliStreamServerRemote; não foi validado com Hilevel real. O transporte exige certificados TLS válidos; não replica a desativação de TLS da referência.

Configuração para distribuição autorizada: assets/enterprise-vendor/closeli.json via enterpriseVendorDir, com apiHost, discoveryHost, productKey, productSecret, inventoryKey e relayRegistrationId, específicos de integração autorizada. Não incluir segredos de servidor no aplicativo. O build sem essa configuração não oferece login funcional. A configuração não pode ser fornecida pelo usuário comum na interface.

Limites: H.264/H.265 ainda não implementados; somente quadros JPEG completos são exibidos. Sem teste de conta real, validação de certificado real do relay, persistência de token e distribuição autorizada, não há release funcional. Gwell ainda depende de SDK/configuração. Não confundir testes de UI/compilação com acesso a câmera real. Nenhuma assinatura ou dispositivo é modificado no fabricante.
