# Integrações — estado verificável

O catálogo inicial identifica cinco aplicativos pelo nome e pelo pacote Android. A identificação não comprova contrato de deep link, autenticação, streaming ou compatibilidade com uma câmera física.

| Aplicativo | Pacote Android | Abertura por câmera |
|---|---|---|
| Yoosee | `com.yoosee` | Não verificada |
| iCSee | `com.xm.csee` | Rota de atalho observada na versão estudada; teste real pendente |
| V380 | `com.macrovideo.v380` | Não verificada |
| V380 Pro | `com.macrovideo.v380pro` | Não verificada |
| Hilevel | `com.sotaviz.hilevelen` | Não verificada |

V380 e V380 Pro são variantes separadas. A disponibilidade indicada pelo Android significa apenas que o aplicativo pode ser encontrado e aberto; não representa estado online da câmera.

## Escopo do aplicativo

O app reconhece nomes, pacotes conhecidos e alguns esquemas de fabricante verificados. Não segue links QR, não infere a marca a partir de um serial e não seleciona um aplicativo externo arbitrário. O usuário pode escolher um dos aplicativos conhecidos manualmente, conforme o manual da câmera.

Se o aplicativo não estiver instalado, obtenha-o somente pelo canal oficial indicado pelo fabricante. O Enterprise Cams não aponta para lojas, não baixa APKs e não realiza instalação. O usuário deve instalar/configurar o aplicativo do fabricante e confirmar que a câmera funciona nele; então o painel pode abrir esse aplicativo.

A abertura do aplicativo do fabricante não é integração nativa. Vídeo e controles dentro do Enterprise Cams continuam dependentes de conectores próprios e testes com hardware. Credenciais e autorização permanecem sob responsabilidade do serviço do fabricante.

O manifest consulta os cinco pacotes conhecidos e permite consultar aplicativos lançáveis apenas quando essa escolha é iniciada pelo usuário. Não usa `QUERY_ALL_PACKAGES`, acessibilidade, root, instalação silenciosa ou sobreposição.

## Referências Android

- [Visibilidade por pacotes específicos](https://developer.android.com/training/package-visibility/declaring)
- [PackageManager.getLaunchIntentForPackage](https://developer.android.com/reference/android/content/pm/PackageManager#getLaunchIntentForPackage(java.lang.String))
- [Intents e filtros](https://developer.android.com/guide/components/intents-filters)

## Verificação técnica

Testes unitários verificam reconhecimento offline de identificadores conhecidos e rejeição de entradas não catalogadas. Testes no emulador não comprovam login, vídeo ou controles em câmeras reais. A análise dos pacotes recebidos está em `ANALISE-APKS.md`; APKs e desmontagens de terceiros não fazem parte deste repositório.
