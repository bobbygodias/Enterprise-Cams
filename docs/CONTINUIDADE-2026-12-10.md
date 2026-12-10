# Checkpoint — 10/12/2026 — Enterprise Cams

## Identidade e objetivo
Repositório: `bobbygodias/Enterprise-Cams`. Base auditada: `main` em `9ff654c3313923e1ecf6d7ea6f40a45ab44be359`. Objetivo prioritário: integrar contas e vídeo Yoosee/Gwell e Hilevel/Closeli **dentro do app**, sem depender de launcher externo, mantendo autenticação pelo próprio fabricante. Não gerenciar pagamentos ou modificar dispositivos. Preservar ícone e identidade visual existentes.

## Estado verificado no código
- Cadastro, busca, favoritos e backup locais, QR sem abertura automática de endereços desconhecidos.
- Yoosee/Gwell: cliente HTTP independente, assinatura de requisições e inventário, seleção no painel; vídeo via SDK opcional, indisponível no APK público sem configuração e SDK autorizados.
- Hilevel/Closeli: formulário de login, inventário, descoberta de relay e tentativa de reprodução via conexão TLS e decodificador Android. O código existe; **não foi validado com conta e câmera físicas**. Não há registro autorizado de cliente incluído na compilação pública.
- Workflow `Android build and QA` da `main` no commit indicado passou no run 46326538772 (29/11/2026). O êxito do CI não equivale a vídeo ao vivo.
- PRs #2, #3, #4 e #8 permanecem rascunhos abertos sobre bases anteriores. Não mesclar automaticamente; partes já podem estar integradas ou obsoletas.

## Trabalho desta branch
`fix/closeli-http-response-bounds-20261210` adiciona limite de 4 MiB à leitura de respostas HTTPS Hilevel *antes* do parse JSON, testes válidos/inválidos/limite, atualização do README e documentação de privacidade. Nenhuma alteração em autenticadores, protocolos de assinatura, segredos, links de câmera, permissões, cobrança ou usuários.

## Pendências para um APK final verdadeiramente funcional
1. Cadastro autorizado de desenvolvedor e parâmetros compatíveis das contas Yoosee e Hilevel, sem copiar chaves dos aplicativos oficiais.
2. SDK de mídia Gwell compatível (se a alternativa própria de vídeo não estiver implementada e validada).
3. Login, inventário e reprodução testados em hardware real de ambos os ecossistemas; assegurar que relay TLS apresente identidade de servidor verificável.
4. Testes de reconexão, perda de rede, troca de aplicativo, dispositivos offline, erros de autenticação, recursos de câmera suportados e UI em tablet/celular.
5. Preparação de release com assinatura estável, documentação de instalação, testes de regressão e política explícita de tratamento de dados. **Não publicar release como funcional antes desses testes.**

## Continuidade
Não tocar `main`, nem fazer merge/release sem validação. Preservar histórico, credenciais fora do Git, builds verificáveis, licença aberta e testes. Este checkpoint não substitui a documentação viva.
