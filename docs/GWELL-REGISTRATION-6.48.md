# Correção da assinatura Gwell — 29/11/2026

Fonte: Yoosee_6.48.apks fornecido pelo proprietário, base.apk classes8.dex e classes9.dex, tabelas de métodos e campos. A chamada anterior register(long,String) não consta no contrato 6.48. Assinaturas observadas:

- register(long,String,IIoTVideoInitializer.DevIdType)
- register(long,String,IIoTVideoInitializer.DevIdType,String,IIoTVideoInitializer.P2PPortType,short,String)
- DevIdType: DID, THIRD_ID, TID; a referência DID está presente em classes8.dex, junto da interface de registro.

A escolha DID é uma hipótese de integração fundamentada nessa referência, ainda não verificada em execução real com um SDK autorizado. O adaptador resolve a assinatura antes do login, seleciona DID por nome (não ordinal) e conserva a alternativa antiga de dois argumentos. Não altera credenciais, dispositivos ou assinaturas. Testes sintéticos cobrem ambas as assinaturas. A disponibilidade de um SDK compatível e sua configuração de distribuição continuam pendentes.
