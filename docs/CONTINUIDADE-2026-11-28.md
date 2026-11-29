# Continuidade — 28/11/2026

Esta branch corrige o bloqueio do build e remove o launcher residual e o fixture de aplicativo externo. Não é beta funcional: autenticação, inventário, vídeo e controles nativos ainda não estão implementados nesta branch. Nenhuma conexão simulada conta como autenticação.

Próximo passo: integração direta com os serviços existentes dos fabricantes, usando credenciais de desenvolvimento autorizadas, sem intermediação própria, aplicativos externos ou loja. Os testes de integração devem verificar autenticação real, inventário e vídeo com conta autorizada; o teste atual verifica apenas que não há dependência do aplicativo externo. Os testes de CRUD do launcher antigo devem ser recuperados e adaptados à integração nativa.

## Atualização do adaptador Gwell
A branch contém agora um caminho de login, inventário e vídeo nativo condicionado ao SDK e cadastro de cliente compatíveis. Corrigida a ordem dos parâmetros de `setPlatformInfo` com base no construtor `PlatformData` do arquivo fornecido. Hilevel: serviços e interfaces identificados no APK; ainda sem implementação testada. O build sem distribuição SDK/configuração de cliente não constitui beta funcional. Nenhuma chave de outro aplicativo, conta pessoal ou token de sessão foi incluído.
