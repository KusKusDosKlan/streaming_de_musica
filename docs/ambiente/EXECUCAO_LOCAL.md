# Como rodar o projeto no seu computador

O objetivo da tarefa #7 é repetir os testes em dois computadores. Use dados inventados. Você pode fazer isso com o servidor do Azure desligado.

## Escolha como preparar o banco

- **Já tem o MySQL Server no Windows?** Use o [passo a passo do Windows](../../infra/windows/README.md). O Workbench sozinho só dá acesso a um servidor existente. Para o e-mail, você pode usar o Mailpit da etapa 2.
- **Vai usar Docker?** Siga as etapas 1 a 4 abaixo. O Docker permite executar programas separados, em ambientes chamados contêineres. Você vai usar um para o MySQL e outro para o Mailpit, a caixa que recebe e-mails de teste sem enviar mensagens para fora.
- **Está no Android?** Use o VS Code para escrever o aplicativo e o Android Studio para instalar as ferramentas de desenvolvimento (SDK) e o simulador de celular (emulador). Confira a etapa 5.

## Antes de digitar comandos

Abra duas janelas do PowerShell na pasta principal do projeto, onde ficam `api-java-backend` e `admin-panel-php`. Execute uma linha por vez e pare se houver erro. A primeira janela ficará ocupada com o Java. A segunda servirá para conferir o resultado e abrir o painel.

O endereço `127.0.0.1` significa o próprio computador. O número depois dos dois-pontos é a **porta**, que identifica o serviço. O banco instalado no Windows usa 3306 e o exemplo com Docker usa 3307. Para receber e-mails, o Mailpit usa o protocolo de envio chamado SMTP na porta 1025. Para ler as mensagens, abra a porta 8025 no navegador.

## 1. Ferramentas nos computadores

| Quem | Instalar ou conferir | Verificar |
| --- | --- | --- |
| Todos | Git e editor. No computador de integração, Docker com contêineres Linux para os dois serviços de teste ou equivalentes locais | `git --version` e `docker version` |
| Java e web | Kit de desenvolvimento do Java (JDK 17), Maven para preparar e testar o projeto (sugestão 3.9.x), MySQL 8.x e caixa SMTP local | `java -version` e `mvn -version` devem indicar o mesmo JDK 17. O projeto usa Spring Boot 3.5.16 via Maven. |
| Painel | PHP 8.2 ou superior com HTTPS habilitado, Composer 2 | `php -v`, `php -m`, `composer --version` |
| Android | Android Studio, SDK, emulador ou celular com depuração autorizada, JDK e Node compatíveis com o template escolhido | `adb devices`, `node --version`, `npm --version` e Gradle Wrapper após gerar o projeto nativo |

Registre as versões e o sistema operacional na tarefa #7. O repositório declara React Native 0.87.0, React 19.2.0 e CLI 20.0.0. Confira as dependências exigidas pelo template em #17 antes de fixar Node, SDK, React ou Gradle. A pasta Android inicial só contém um marcador.

## 2. Inicie o banco e o e-mail de teste

**PC dedicado do Senac.** Siga o [roteiro do Windows](../../infra/windows/README.md) para MySQL nativo na porta 3306 com conexão criptografada (TLS) obrigatória. Nesse PC, use apenas o comando do Mailpit abaixo se precisar de SMTP local via Docker. Para iniciar o Java, use a ação `Iniciar` do roteiro. Na seção 3, pule a configuração para Docker e a consulta com `docker exec`. Confira o histórico pelo Workbench.

**Alternativa isolada via Docker.** Na primeira janela, escolha uma senha forte e exclusiva de desenvolvimento. A senha não aparecerá enquanto você digita. O exemplo usa porta local 3307 para evitar conflito com MySQL já instalado. A porta 3306 é interna ao contêiner. Não publique nenhuma destas portas na internet. A senha do usuário de teste fica no ambiente local do contêiner. Use uma máquina de desenvolvimento de confiança.

```powershell
$env:MYSQL_PASSWORD = (Get-Credential -UserName streaming_dev -Message "Banco local").GetNetworkCredential().Password
docker volume create streaming-dev-data
docker run -d --name streaming-db -p 127.0.0.1:3307:3306 --mount source=streaming-dev-data,target=/var/lib/mysql -e MYSQL_RANDOM_ROOT_PASSWORD=yes -e MYSQL_DATABASE=streaming_app -e MYSQL_USER=streaming_dev -e MYSQL_PASSWORD mysql:8.4
docker run -d --name streaming-mail -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit:v1.27.4
docker ps
```

Na inicialização do MySQL aguarde a criação da base. Faça a consulta abaixo com a senha escolhida até obter o resultado 1. A senha aleatória de root pode aparecer no log de inicialização do MySQL. Nunca compartilhe o log bruto. Acesse [Mailpit](http://127.0.0.1:8025) e confirme que a caixa local está acessível.

```powershell
docker exec -it streaming-db mysql -ustreaming_dev -p streaming_app -e "SELECT 1"
```

Em outra sessão com os mesmos contêineres, use `docker start streaming-db streaming-mail` em vez de recriá-los. Repita apenas a linha de leitura da senha anterior. O volume conserva os dados iniciais e alterar o ambiente não redefine a senha do banco existente.

## 3. Inicie o Java e confira se ele responde

Se escolheu Docker, continue na primeira janela. O Spring Boot inicia o programa Java com as configurações temporárias que você digitar. Copiar um arquivo .env não configura o Spring automaticamente. O endereço JDBC com SSL desabilitado vale apenas para o serviço local isolado. A chave de desenvolvimento abaixo é temporária. Ao reiniciar com outra chave, tokens assinados antes deixam de validar.

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:SERVER_ADDRESS = "127.0.0.1"
$env:SERVER_PORT = "8080"
$env:DB_URL = "jdbc:mysql://127.0.0.1:3307/streaming_app?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true"
$env:DB_USERNAME = "streaming_dev"
$env:DB_PASSWORD = $env:MYSQL_PASSWORD
$env:MAIL_HOST = "127.0.0.1"
$env:MAIL_PORT = "1025"
$env:MAIL_SMTP_AUTH = "false"
$env:MAIL_SMTP_STARTTLS = "false"
$env:APP_PUBLIC_BASE_URL = "http://localhost:8080"
$key = New-Object byte[] 64
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($key)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($key)
Set-Location api-java-backend
mvn clean verify
mvn spring-boot:run
```

Execute a última linha somente se a anterior terminar com sucesso. Use outra base para os testes de persistência que modificam dados. O teste da estrutura inicial só verifica a existência da classe principal. O Flyway aplica as mudanças nas tabelas em ordem. Na segunda janela, confira se o Java responde e se cada mudança foi aplicada.

```powershell
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
docker exec -it streaming-db mysql -ustreaming_dev -p streaming_app -e "SELECT version, success FROM flyway_schema_history"
```

Procure `UP` na resposta do Java e `1` na coluna `success` de cada alteração do banco. Em caso de falha, verifique primeiro disponibilidade do banco, URL, usuário, SMTP e mensagens do Flyway. Preserve a V1 compartilhada. A configuração inicial de segurança bloqueia as outras rotas. Um erro na raiz ainda não comprova que o Java falhou.

## 4. Conferência do painel existente

Na segunda janela, a partir da raiz do projeto, confira somente o ambiente. A implementação de #18 começa após a conclusão do Java.

```powershell
Set-Location admin-panel-php
$env:STREAMING_API_BASE_URL = "http://127.0.0.1:8080/api/v1/"
composer install
composer check-platform-reqs
Get-ChildItem app,config,public -Recurse -Filter *.php | ForEach-Object { php -l $_.FullName }
php -S 127.0.0.1:8000 -t public
```

Acesse [o painel local](http://127.0.0.1:8000). Por enquanto, a página inicial abre sem pedir senha. Na #18, cada administrador terá seu próprio acesso. O servidor embutido do PHP serve ao teste local.

## 5. Conecte o Android e registre o resultado

- Em #17, gere o projeto nativo em uma pasta temporária separada com o template compatível. Compare o manifesto e os arquivos nativos com os existentes. Incorpore as mudanças em branch própria preservando o TypeScript. Registre a versão do template e o arquivo de lock.
- O emulador Android padrão alcança o computador por `http://10.0.2.2:8080/api/v1`. Com um aparelho USB autorizado, use `adb reverse tcp:8080 tcp:8080` e `http://127.0.0.1:8080/api/v1` no build de depuração. Assim, o Java pode continuar aceitando conexões só no próprio computador. Retire o túnel com `adb reverse --remove tcp:8080`.
- O cliente inicial tem a URL fixa em `src/api/apiClient.ts`. Implemente a configuração por ambiente. Se o Android bloquear HTTP local, limite qualquer exceção ao build de depuração. A homologação usa HTTPS.
- Em `mobile-app-reactnative`, execute `npm ci` com lock aprovado ou `npm install` para produzir o primeiro lock compatível. Rode `npm run typecheck`, depois `npm start` e, em outra janela nessa pasta, `npm run android`. Registre se testou em emulador ou aparelho real.
- Quando a #10 estiver pronta, faça cadastro fictício e confira recebimento no Mailpit, sem anexar links com tokens. No fim use Ctrl+C nos terminais dos servidores e, se usou os dois contêineres, rode `docker stop streaming-db streaming-mail`. Se usou só o Mailpit, rode `docker stop streaming-mail`. Feche as janelas com variáveis confidenciais.

| Evidência por máquina | Preencher após executar |
| --- | --- |
| Ambiente | Sistema, ferramentas, commit e portas |
| Java | Resultado do build, health, migrations e SMTP |
| PHP | Validação de sintaxe e página inicial |
| Android | Versões e estado real de #17, incluindo impedimentos |
| Reprodução | Quem repetiu, o que divergiu e como corrigiu |

[Plano por Issue](../PLANO-v0.1.0.md) · [MySQL no Docker](https://hub.docker.com/_/mysql) · [Mailpit](https://mailpit.axllent.org/docs/install/docker/) · [Android e rede local](https://developer.android.com/studio/run/emulator-networking) · [Android por USB](https://reactnative.dev/docs/running-on-device)
