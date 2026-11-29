# Gwell: integração do transporte HTTP ao login existente

Fonte: APK Yoosee 6.48, classes10.dex, HttpUtils.md5, MD5.getMD5ofStr e MD5.byteHEX. A leitura das instruções confirma getBytes(), String.length() e atualização do MD5 pelo comprimento da string; a tabela de caracteres contém 0–9 e A–F. Vetores sintéticos conferidos com hashlib, incluindo Unicode.

O cliente HTTP recebe a senha comum e realiza essa codificação internamente. O fluxo de login da interface existente pode selecionar o transporte independente se o arquivo gwell.json provisionar httpRegistration (appId, appVersion, anonymousAccessId, anonymousKey de registro autorizado). Não pede dados técnicos ao usuário, não tenta uma segunda autenticação após recusa e não inclui valores extraídos de outra aplicação.

Ainda é uma integração híbrida: o SDK compatível permanece necessário para inventário, registro da mídia, player e logout. O APK atual não contém o registro autorizado nem o SDK. O contrato HTTP independente e sua assinatura não foram validados no servidor real; o formato da senha foi confirmado por análise estática, não por execução da biblioteca original. Não apresentar como release funcional.
