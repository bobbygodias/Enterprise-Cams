# 29/11/2026 — Continuidade Enterprise Cams: somente Yoosee e Hilevel

Escopo acordado: duas contas existentes, inventário automático, vídeo direto, ausência de anúncios, manutenção dos serviços pagos associados às contas, Android celular/tablet. Outros fabricantes ficam fora do escopo atual. Não transferir, excluir, comprar ou modificar assinaturas/câmeras no servidor.

Referência indicada por Bobby: https://github.com/selfeky/closeli (árvore 4fbf0f71260479378a09cb119c3f631a81f1b6dc), derivada de https://github.com/radzki/CloseliStreamServerRemote. A implementação Python mostra uma alternativa sem SDK para login por formulário HTTPS, inventário autenticado e descoberta de relay. Nenhuma chave de outro aplicativo foi copiada. A implementação Kotlin independente CloseliCloudClient inclui as três operações, TLS padrão do Android, proibição de redirecionamento e testes com respostas sintéticas. Os algoritmos legados MD5/DES são exigências observadas do protocolo, não mecanismos novos de armazenamento ou proteção local.

Limites: falta conectar essa camada à interface e implementar o transporte de vídeo pelo relay com autenticação TLS verificável; não há configuração comercial autorizada incorporada nem validação com contas reais. A variante observada no projeto externo precisa ser confirmada para Hilevel. O SDK Gwell e a configuração de cliente ainda não estão distribuídos no build público. Não publicar como versão funcional. O Actions 46310583035 concluiu com sucesso antes deste commit; isso não comprova login ou vídeo.

A configuração regional deve ser automática, sem GPS. Os usuários mantêm pagamentos com o fabricante; o aplicativo não administra pagamentos nem modifica vínculos de câmera.
