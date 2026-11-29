# Gwell HTTP: transporte e sessão

O transporte independente executa o contrato HTTP observado, com TLS padrão, host fixo, limites de resposta, sem redirecionamento e com assinatura aplicada aos bytes exatos enviados. A sessão obtida é passada à assinatura de inventário. Os testes exercitam o fluxo integrado com transporte e assinante sintéticos.

Não é um backend pronto para a interface: falta implementar/provisionar o assinante aceito pela Gwell, confirmar paginação completa, codificação de senha e transporte de mídia. Não usa chave de terceiros. Não distribuir este APK como funcional.
