# Privacidade e limites de segurança

O Enterprise Cams é um painel Android sem anúncios ou telemetria próprios nesta base pública. **A ausência de telemetria própria não significa ausência de comunicação com os fabricantes:** ao utilizar contas e vídeo, os dados necessários são enviados aos serviços de nuvem já associados às câmeras.

## Dados armazenados localmente
- O painel persiste nomes, locais, fabricantes, favoritos e rascunhos de cadastro em DataStore local.
- Um identificador aleatório da instalação é mantido nas preferências do aparelho para integrações de conta (Yoosee e Hilevel).
- Sessões de nuvem e senhas digitadas não fazem parte do backup exportado; o código do painel mantém as sessões em memória enquanto a tela da aplicação está ativa.
- A função de backup cria um arquivo JSON legível, **não criptografado**, no destino escolhido pelo usuário. Trate esse arquivo como informação privada.

## Rede e acesso a câmeras
- Autenticações e inventários de conta dependem de configuração autorizada pelos respectivos fabricantes, não distribuída no APK público.
- O cliente HTTP exige HTTPS com validação padrão do Android e rejeita redirecionamentos automáticos; o relay Hilevel também exige TLS e validação do nome do servidor.
- A partir desta revisão, respostas HTTPS da nuvem Hilevel são limitadas a 4 MiB antes do processamento JSON, para reduzir risco de consumo excessivo de memória.
- QR é analisado localmente. Um QR desconhecido não é usado para acessar arbitrariamente um endereço remoto.

## Permissões e backups
- O app solicita permissão de câmera para leitura de QR e acesso à internet para operações de nuvem.
- Backup automático do Android está desabilitado no manifesto desta versão.
- Remover um acesso local **não** exclui câmera, gravações, conta ou assinatura nos serviços externos.

## Estado de validação
Testes de código e emulador não comprovam privacidade ou compatibilidade de um SDK de fabricante, nem transmissão com câmera real. Não insira credenciais reais em versões de teste cuja origem ou configuração não tenha sido verificada. Não versione contas, segredos, tokens ou arquivos privados de configuração.
