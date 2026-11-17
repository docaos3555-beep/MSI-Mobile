# MSI Mobile — Starter 0.1.0

Projeto Android nativo inicial para o conceito MSI Mobile, pensado primeiro para POCO X6 Pro / Android 16.

## Estado real desta entrega
- Estrutura inicial de projeto Android Studio.
- Primeira tela de interface escura com identidade vermelha.
- Campos para resolução e densidade/menor largura.
- Botões de aplicar, perfil Free Fire e restaurar ainda desativados.
- Nenhum comando é executado nesta versão; não há risco de alterar a tela acidentalmente.

## Próxima etapa
Integrar Shizuku de forma segura (permissão explícita), consultar `wm size` e `wm density`, guardar os valores originais e só então habilitar aplicação/restauração com validação e confirmação.

## Limitações
- Um APK não pode alterar livremente resolução, GPU ou sensibilidade física sem permissões adequadas.
- Ajustes de resolução/densidade normalmente exigem shell privilegiado via ADB/Shizuku ou acesso equivalente.
- FPS, temperatura e dados de GPU variam conforme o que o fabricante expõe ao Android.
- Não inclui overclock de GPU.

## Como abrir
Abra a pasta do projeto no Android Studio atualizado. O Gradle fará a sincronização e poderá solicitar a instalação do Android SDK 35. Depois use Build > Build Bundle(s) / APK(s) > Build APK(s).

Este repositório é código-fonte inicial, não um APK compilado nem testado em aparelho físico.
