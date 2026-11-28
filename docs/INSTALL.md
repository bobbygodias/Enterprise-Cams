# Instalação para desenvolvimento e testes

Este repositório não publica um instalador de produção. Para testar, compile o APK debug com o comando `./gradlew :app:assembleDebug`; o arquivo será gerado em `app/build/outputs/apk/debug/app-debug.apk`. Ele usa assinatura de debug e não é uma versão de distribuição final.

Instale o APK apenas em um dispositivo de teste sob seu controle, seguindo as confirmações de segurança do Android. A assinatura de debug pode mudar entre compilações; exporte o backup local antes de substituir uma instalação existente se quiser preservar os cadastros.

Para configurar uma câmera, selecione o aplicativo identificado no QR ou indicado no manual do fabricante. Se estiver ausente, procure o canal oficial do próprio fabricante. O Enterprise Cams não instala nem hospeda apps de terceiros.

O painel exporta nomes, locais e favoritos em JSON. O backup não contém senhas nem gravações; guarde-o em local privado.

O leitor QR processa a imagem neste aparelho. Links externos não são seguidos ou abertos automaticamente; QR com serial isolado exige seleção manual conforme o manual da câmera.
