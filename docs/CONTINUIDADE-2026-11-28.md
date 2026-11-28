# Continuidade — 28/11/2026

Esta branch corrige o bloqueio do build e remove o launcher residual e o fixture de aplicativo externo. Não é beta funcional: autenticação, inventário, vídeo e controles nativos ainda não estão implementados nesta branch. Nenhuma conexão simulada conta como autenticação.

Próximo passo: integração direta com os serviços existentes dos fabricantes, usando credenciais de desenvolvimento autorizadas, sem intermediação própria, aplicativos externos ou loja. Os testes de integração devem verificar autenticação real, inventário e vídeo com conta autorizada; o teste atual verifica apenas que não há dependência do aplicativo externo. Os testes de CRUD do launcher antigo devem ser recuperados e adaptados à integração nativa.
