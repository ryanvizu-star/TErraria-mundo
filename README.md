# Conexao Terraria

Prot�tipo Android para compartilhar o IPv4 do Wi-Fi e a porta padrao do Terraria. O aplicativo somente l� o endere�o de rede. O mundo roda no Terraria. O modo T�nel usa o intermedi�rio TCP inclu�do no projeto e requer configura�ao externa.

## Compilar

Use JDK 17, Gradle 8.9 e Android SDK 35 com as ferramentas de build instaladas. Execute `gradle :app:assembleDebug` na raiz do projeto. O APK de teste fica em `app/build/outputs/apk/debug/app-debug.apk`.

## Testar

1. Conecte o Android e o notebook � mesma rede Wi-Fi. Atualize o Terraria nos dois.
2. No app, copie ou compartilhe o endere�o. Abra o Terraria no celular e mantenha o mundo hospedado no multiplayer.
3. No Terraria da Steam, adicione um servidor com o IP mostrado e a porta 7777. Se a sessao aparecer no multiplayer local, tente entrar por ela tamb�m.
4. Se o IP nao responder, com o mundo aberto execute `Test-NetConnection IP_DO_CELULAR -Port 7777` no PowerShell para distinguir falta de conexao TCP de falha dentro do jogo.

## Testar entre redes

O intermedi�rio precisa de um dom�nio com certificado TLS v�lido para o Android e de duas portas TCP p�blicas. Configure um host Node.js com as portas 7443 (Android) e 7777 (Steam). Use as seguintes vari�veis no processo que roda `node relay.mjs`:

| Vari�vel | Valor |
| --- | --- |
| RELAY_TOKEN | Chave aleat�ria com 64 caracteres hexadecimais min�sculos. Gere com `node -e "console.log(require('node:crypto').randomBytes(32).toString('hex'))"`. |
| TLS_CERT | Caminho para o certificado PEM com a cadeia completa. |
| TLS_KEY | Caminho para a chave privada PEM do certificado. |
| GUEST_IP | IP p�blico de origem do notebook, visto pelo servidor. Use IPv4 ou IPv6 conforme a conexao. Atualize se o IP mudar. |

Use o dom�nio diretamente no host TCP, sem proxy HTTP. O relay aceita um jogador autorizado por vez. A chave privada � usada apenas no Android. A conexao Android-relay � criptografada; a conexao Steam-relay usa o TCP do Terraria. Configure tamb�m senha no mundo, se o jogo oferecer essa op�ao.

Abra o app Android, preencha dom�nio e chave e toque em Iniciar t�nel. Em seguida, abra e mantenha o mundo no multiplayer. No Steam, tente entrar no mesmo dom�nio pela porta 7777. Ao terminar, toque em Parar t�nel. A conexao do jogo ao endere�o local 127.0.0.1:7777 no Android ainda precisa ser validada no aparelho. O teste automatizado do intermedi�rio simula o Android e a Steam e confirma encaminhamento nos dois sentidos.

