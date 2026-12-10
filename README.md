# Reflexão

App Android (Kotlin + Jetpack Compose) que, todo dia, gera uma notificação com o versículo do dia.
Ao tocar na notificação, o app monta uma imagem com o versículo e abre o WhatsApp para você
escolher "Meu status" (modelo semi-automático: nada é enviado para contatos).

## Como compilar

Suba este projeto na branch `main`. O GitHub Actions (`.github/workflows/build.yml`) compila e
guarda o APK em **Actions > Build APK > Artifacts > Reflexao-APK**.

## Como ampliar

Novas fontes de conteúdo (reflexões próprias, outros textos) são classes que implementam
`ContentSource` (pasta `content/`) e entram na lista `ContentSources.all`.
