# Conexão Terraria

Protótipo Android para compartilhar o IPv4 do Wi-Fi e a porta padrão do Terraria. O aplicativo somente lê o endereço de rede. O mundo roda no Terraria. O modo Túnel usa o intermediário TCP incluído no projeto e requer configuração externa.

## Compilar

Use JDK 17, Gradle 8.9 e Android SDK 35 com as ferramentas de build instaladas. Execute `gradle :app:assembleDebug` na raiz do projeto. O APK de teste fica em `app/build/outputs/apk/debug/app-debug.apk`.

## Testar

1. Conecte o Android e o notebook à mesma rede Wi-Fi. Atualize o Terraria nos dois.
2. No app, copie ou compartilhe o endereço. Abra o Terraria no celular e mantenha o mundo hospedado no multiplayer.
3. No Terraria da Steam, adicione um servidor com o IP mostrado e a porta 7777. Se a sessão aparecer no multiplayer local, tente entrar por ela também.
4. Se o IP não responder, com o mundo aberto execute `Test-NetConnection IP_DO_CELULAR -Port 7777` no PowerShell para distinguir falta de conexão TCP de falha dentro do jogo.

## Testar entre redes

O intermediário precisa de um domínio com certificado TLS válido para o Android e de duas portas TCP públicas. Configure um host Node.js com as portas 7443 (Android) e 7777 (Steam). Use as seguintes variáveis no processo que roda `node relay.mjs`:

| Variável | Valor |
| --- | --- |
| RELAY_TOKEN | Chave aleatória com 64 caracteres hexadecimais minúsculos. Gere com `node -e "console.log(require('node:crypto').randomBytes(32).toString('hex'))"`. |
| TLS_CERT | Caminho para o certificado PEM com a cadeia completa. |
| TLS_KEY | Caminho para a chave privada PEM do certificado. |
| GUEST_IP | IP público de origem do notebook, visto pelo servidor. Use IPv4 ou IPv6 conforme a conexão. Atualize se o IP mudar. |

Use o domínio diretamente no host TCP, sem proxy HTTP. O relay aceita um jogador autorizado por vez. A chave privada é usada apenas no Android. A conexão Android–relay é criptografada; a conexão Steam–relay usa o TCP do Terraria. Configure também senha no mundo, se o jogo oferecer essa opção.

Abra o app Android, preencha domínio e chave e toque em Iniciar túnel. Em seguida, abra e mantenha o mundo no multiplayer. No Steam, tente entrar no mesmo domínio pela porta 7777. Ao terminar, toque em Parar túnel. A conexão do jogo ao endereço local 127.0.0.1:7777 no Android ainda precisa ser validada no aparelho. O teste automatizado do intermediário simula o Android e a Steam e confirma encaminhamento nos dois sentidos.

