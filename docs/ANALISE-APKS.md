# Análise técnica dos aplicativos recebidos

Este documento registra observações estáticas feitas sobre arquivos fornecidos para estudo de interoperabilidade. As versões analisadas não devem ser tratadas como versões atuais. A presença de uma tela, componente ou biblioteca em um pacote não comprova API pública, funcionamento dinâmico ou compatibilidade com câmera física.

## iCSee

Pacote `com.xm.csee`. Na versão estudada foi observada uma rota interna de atalho por identificador de dispositivo, usando a activity `com.xworld.activity.welcome.view.WelcomePageActivity`, ação `VIEW`, extra `xmApp=addShortCut` e `DESK_DEVICE_ID`. É uma observação estática; não habilita o fluxo no Enterprise Cams nem garante compatibilidade futura.

## Hilevel

Pacote `com.sotaviz.hilevelen`. O manifest estudado expõe a activity de início e esquemas próprios. Componentes de validação de licença encontrados estaticamente não demonstram por si só como o aplicativo se comporta em execução. Não criar intents não documentadas nem tentar contornar verificações do fornecedor.

## Yoosee

Pacote `com.yoosee`. O esquema `yoosee://share` observado conduz a uma experiência web sujeita às condições do aplicativo. Não comprova reprodução nativa por identificador de câmera.

## XMEye

Pacote `com.mobile.myeye`, versão recebida 1.6.2.46. A rota de notificação examinada trata dados de alarme, não comprova abertura direta de vídeo ao vivo. Nenhum dado de autenticação foi extraído ou reutilizado.

## Limitações e manuseio

Não há APKs de fabricantes ou desmontagens armazenados neste repositório. Esta documentação não recomenda distribuição de binários de terceiros, instalação fora do canal indicado pelo fabricante, modificação de componentes de proteção ou reutilização de credenciais. O Enterprise Cams deve usar integrações autorizadas e documentadas e validar qualquer suporte com dispositivos reais.
