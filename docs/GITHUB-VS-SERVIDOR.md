# Homologação no Azure

**Decisão.** A equipe fará o aceite local da [v0.1.0](PLANO-v0.1.0.md) e usará Azure para demonstrar pela internet a versão aprovada. Este roteiro descreve uma implantação proposta. Não existe evidência de publicação nestas instruções.

O Azure hospeda as aplicações de teste. O MySQL 8.4 fica no PC Windows dedicado, que precisa de energia, internet e manutenção para atender a API quando a ponte estiver ativa. O MySQL gerenciado foi recusado na região da assinatura. A integração híbrida ainda precisa de implementação e teste. Consulte o [procedimento Azure](../infra/azure/README.md) e a [preparação do Windows](../infra/windows/README.md).

## 1. Caminho previsto para a homologação

```mermaid
flowchart TD
    WEB[Navegador] -->|HTTPS| JAVA[Container Apps · Java e Thymeleaf]
    APP[Android] -->|HTTPS| JAVA
    ADM[Administrador] -->|HTTPS restrito| PHP[Container Apps · PHP]
    PHP -->|API com token individual| JAVA
    JAVA -.->|SQL local ao contêiner| CLIENTE[Adaptador TCP da API]
    CLIENTE -.->|WSS 443| RELAY[Azure Relay futuro]
    PC[Conector no Windows] -.->|WSS 443 de saída| RELAY
    PC -->|TCP local| DB[(MySQL 8.4 no PC)]
    JAVA --> SMTP[SMTP de homologação]
    JAVA -. versão futura .-> BLOB[Blob privado]
```

As linhas pontilhadas indicam a ponte pendente. As duas extremidades iniciam conexões de saída e precisam transportar os bytes SQL nos dois sentidos. A página de teste atual não consulta o banco.

O projeto e o histórico ficam no GitHub. O Azure Container Registry (ACR) armazena imagens aprovadas. O Azure Container Apps (ACA) executa cada serviço em um contêiner Linux separado. O APK roda no Android. O domínio padrão do Java já permite acessar site e API. O site usa páginas do Thymeleaf e o Android usa o prefixo `/api/v1`.

| Item | Onde fica | Quem utiliza |
| --- | --- | --- |
| Fontes, migrations, manifests, locks e modelos sanitizados | Repositório | Equipe e CI |
| JAR + Java 17 e imagem PHP com dependências Composer | ACR, identificados pelo SHA e pelo digest da imagem | ACA obtém as imagens usando identidade gerenciada |
| Chaves, senhas e configuração privada | Key Vault com referências no ACA ou segredos do próprio ACA | Cada aplicação recebe apenas os valores necessários |
| Contas e metadados | MySQL 8.4 no Windows dedicado | Java e rotina autorizada de migração |
| Logs operacionais e alertas | Azure Monitor e destino de logs escolhido | Responsáveis com acesso limitado |
| Backup e dados restaurados | Cópia protegida fora do PC e instância de restauração isolada | Titular e suplente autorizados |
| Faixas e capas privadas | Blob Storage privado em versão posterior | Java autoriza o acesso. O Git e o disco temporário do contêiner não guardam a biblioteca. |

## 2. Antes de contratar serviços

1. Confirmar assinatura, crédito disponível, responsável pela cobrança, teto mensal em reais, região dos aplicativos e data de desligamento. Sem verba aprovada, manter [o laboratório local](ambiente/EXECUCAO_LOCAL.md).
2. Na [calculadora do Azure](https://azure.microsoft.com/pt-br/pricing/calculator/), simular horas de uso de CPU e memória das duas aplicações, ACR, logs, eventual DNS residual, Key Vault, backup, ponte futura e saída de dados. Comparar uma janela de demonstração com um mês inteiro. O registro e a infraestrutura de rede podem gerar custos mesmo com os aplicativos parados.
3. Preservar o grupo existente `rg-streaming-hml`. Usar etiquetas de ambiente, responsável e data de revisão. Em **Cost Management → Budgets**, criar alertas, em 50%, 75%, 90% e 100%. O alerta não interrompe gastos. Definir quem encerra os recursos com autorização após preservar o que for necessário.
4. Começar com uma réplica por aplicação durante a demonstração se as sessões de navegador ainda forem locais. Como hipótese de teste, reservar 0,5 vCPU e 1 GiB para Java e 0,25 vCPU e 0,5 GiB para PHP em perfil Consumption compatível. Medir inicialização, memória, latência e erros com a concorrência esperada. Uma reinicialização ainda pode encerrar sessões. Antes de escalar horizontalmente, implementar e testar sessões compartilhadas ou outra estratégia adequada.

## 3. Rede e banco no PC dedicado

| Componente | Configuração |
| --- | --- |
| Ambiente ACA | VNet existente em Brazil South, sub-rede `snet-apps` em `10.40.0.0/23` com delegação `Microsoft.App/environments`. Preservar a sub-rede antiga do banco sem usá-la. |
| Java | HTTPS externo 443. Na troca da imagem de teste pela API, ajustar destino interno para 8080 e escuta do Spring para `0.0.0.0`. |
| PHP | Manter ingresso interno. Antes da demonstração, validar um caminho administrativo autorizado até o painel. PHP consome a API e não recebe credenciais SQL nem de Relay. |
| MySQL | 127.0.0.1 no PC. Nenhuma entrada pública nas portas 3306 e 33060. O Spring local deve rodar no mesmo computador. |
| E-mail | Provedor de teste aprovado, por exemplo TCP 587 com autenticação e STARTTLS obrigatório. Manter Mailpit local. |

### Ponte futura, após autorização de custo e rede

O endereço `127.0.0.1` em um Container App aponta para o próprio ambiente da réplica. A [conexão híbrida do Azure Relay](https://learn.microsoft.com/azure/azure-relay/relay-hybrid-connections-protocol) usa [WebSockets com TLS](https://learn.microsoft.com/azure/azure-relay/relay-port-settings). O serviço, sozinho, não oferece uma porta JDBC. Não configurar a URL do Relay como host do MySQL.

1. Antes da publicação, validar a saída WSS 443 na rede do Senac. Preparar um adaptador de TCP compatível em cada ponta. O emissor atende somente em loopback na réplica da API, sem ingresso TCP público. O receptor no PC pode encaminhar apenas ao MySQL local. Exigir autenticação nas duas pontas e separar permissões de envio e escuta.
2. Manter TLS do próprio MySQL dentro da ponte com certificado e nome verificados pelo Java. Definir nome DNS compatível com o certificado que resolva para o adaptador local da réplica. Se isso não for validado, bloquear a publicação. Nunca reduzir a validação para contornar falhas de identidade.
3. Criar uma base de homologação separada do desenvolvimento, com conta de execução limitada e outra de migração. Apenas a API e a rotina autorizada de migração têm acesso SQL. Não usar `root` ou `streaming_dev` na API do Azure.
4. Com o PC acordado, validar consulta pela API no Azure, leitura de registro fictício e retomada após queda controlada do conector. Verificar tempo de resposta, expiração de conexões e ausência de operações duplicadas. Se o PC, o serviço ou o link cair, o que depende de SQL fica indisponível. Interromper novas escritas antes do desligamento planejado.
5. Validar cópia e restauração conforme o [roteiro do Windows](../infra/windows/README.md). Se a ponte não passar nos testes, registrar bloqueio da #47 e reavaliar com o titular um banco privado acessível ao Azure. Não abrir a porta pública nem apresentar o teste local como aceite da nuvem.

## 4. Preparar e publicar a imagem Java

A estação de build ou o CI precisa de Git, Docker para build local ou Azure CLI com ACR Tasks, e ambiente de teste. No Azure, o runtime já faz parte da imagem. Não há instalação manual de Maven, JDK, XAMPP, IIS, Android Studio ou MySQL dentro de uma VM.

Exemplo de `api-java-backend/Dockerfile` para uma futura PR de empacotamento. Antes deste build, rode `mvn clean verify` em ambiente isolado e confira os resultados. O empacotamento abaixo evita repetir a execução dos testes no registro. Revise as imagens-base e fixe os digests aprovados antes de publicar.

```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml ./
COPY src/ ./src/
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/streaming-app-*.jar /app/app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
```

Limitar o contexto a um checkout limpo do commit aprovado. Criar `api-java-backend/.dockerignore` com a lista abaixo. Não armazenar configuração real em recursos Java. Verificar também o contexto enviado ao build remoto.

```text
*
!pom.xml
!src/
!src/**
**/.env*
**/application-local.yml
**/application-secret.yml
**/*.key
**/*.pem
**/*.p12
**/*.pfx
```

Criar o ACR com nome disponível. No terminal autorizado, após conferir a assinatura, o Dockerfile e o custo de build, usar a raiz do repositório. O comando abaixo envia o contexto de build e publica uma imagem. Executar somente durante a homologação autorizada.

```powershell
az account show --query "{subscription:name,id:id}" -o table
$acr = Read-Host "Nome do registro ACR aprovado"
$sha = git rev-parse HEAD
az acr build --registry $acr --image "streaming-java:$sha" ./api-java-backend
```

No portal, associe ao ACA uma identidade gerenciada com permissão de leitura de imagens adequada ao modo de autorização do registro. Para registro RBAC convencional, use `AcrPull`. Verifique a função correspondente se o registro usar ABAC. Desabilite o uso cotidiano de usuário administrador do registro. Use o digest aprovado para implantar a revisão.

## 5. Variáveis, Flyway e verificação do Java

Em **Container Apps → Secrets**, adicione referências aos segredos. Se usar Key Vault, conceda leitura apenas à identidade da aplicação que precisa do valor. Em **Containers → Edit and deploy → Environment variables**, vincule os nomes abaixo a valores ou referências. Registre nomes e responsáveis, nunca os segredos.

| Nome | Valor de homologação ou origem |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` para validar as configurações externas em uma base exclusiva de homologação |
| `SERVER_ADDRESS` e `SERVER_PORT` | `0.0.0.0` e `8080`. Sobrescrever o loopback de `application-prod.yml` só no contêiner. |
| `DB_URL` | Somente após validar a ponte. Modelo `jdbc:mysql://<nome-validado-do-adaptador>:<porta-local>/streaming_hml?sslMode=VERIFY_IDENTITY&serverTimezone=UTC`. Configurar a CA de confiança no Java. |
| `DB_USERNAME`, `DB_PASSWORD` | Conta limitada da aplicação e senha por referência. O perfil atual usa essas credenciais também para Flyway se nada for alterado. |
| `SPRING_FLYWAY_ENABLED` | `false` **somente quando** a etapa de migração separada tiver sido executada e conferida. Manter validação do Hibernate. |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP de homologação autorizado, porta do provedor e conta restrita. Vincular a senha a segredo. No perfil prod a autenticação e o STARTTLS estão habilitados. Confirmar exigência de STARTTLS e validação do certificado no cliente. |
| `APP_PUBLIC_BASE_URL` | Origem HTTPS do Java sem o sufixo da API. Atualizar ao vincular domínio e testar links de conta. |
| `JWT_SECRET` | Segredo exclusivo deste ambiente com tamanho e formato validados pela biblioteca usada em #11. |
| `STORAGE_AUDIO_DIR` | `/tmp/streaming-audio` apenas para satisfazer a configuração atual. Não gravar mídia persistente nesse caminho. |

**Migração recomendada.** Preparar uma rotina autorizada de Flyway no PC, com acesso local à base de homologação. Entregar à rotina as migrations versionadas do mesmo SHA e as credenciais de migração separadas. Rodar `validate`, `migrate` e conferir `flyway_schema_history`. Se falhar, interromper a publicação. Em seguida iniciar o Java com Flyway desativado e credencial de execução. O procedimento ainda precisa ser implementado. Localmente o projeto continua com Flyway na inicialização. Não retirar a permissão de migração sem preparar uma dessas estratégias.

**Saúde e tráfego.** Configure a porta de destino, uma sonda de inicialização com tolerância ao tempo de partida e uma sonda de vida TCP na porta 8080. Para prontidão, confira se `/actuator/health` representa as dependências certas. O estado agregado pode incluir SMTP. Evite reinicializar a aplicação por uma indisponibilidade de e-mail. Separe grupos de saúde quando necessário e exponha somente respostas sem detalhes internos.

Durante a primeira implantação obtenha a URL HTTPS gerada pelo ACA e confirme `APP_PUBLIC_BASE_URL` antes de testar e-mail. Valide HTTP 200 e `UP` em `/actuator/health`, login, refresh, catálogo e 401/403. O health sozinho não confirma que os fluxos funcionam.

## 6. Painel e APK

1. Após #18, preparar imagem própria do painel com PHP compatível com `composer.json`, servidor Apache ou equivalente, extensões exigidas, certificados confiáveis e `composer install --no-dev --optimize-autoloader` usando lock revisado. O document root aponta para `public/`. Rotas não estáticas chegam a `public/index.php`. Excluir .env, uploads e configuração privada da imagem.
2. Em outro Container App, configurar `STREAMING_API_BASE_URL=https://<host-java>/api/v1/`. Não definir token global. O login individual fornece os tokens usados no servidor PHP. Usar cookies Secure, HttpOnly e SameSite adequado. Confirmar proteção de páginas privadas, CSRF e consulta ADMIN, além da restrição do ingresso.
3. O build de homologação Android recebe `https://<host-java>/api/v1`. A constante no código inicial precisa ser substituída em #17. Nenhum segredo do Azure vai para o APK. Testar login e catálogo via dados móveis com Wi-Fi desligado. Um painel restrito à rede da escola não precisa ficar aberto ao celular.
4. Para um endereço próprio, registrar ou usar um domínio autorizado. Em **Custom domains**, adicionar o host `www`, configurar CNAME e TXT conforme o portal e vincular um certificado HTTPS compatível. Validar DNS, links de e-mail e configurações dos clientes. Ter URL pública não garante indexação em mecanismos de busca.
5. Depois da fundação, subir uma faixa autorizada para Blob privado e guardar no MySQL apenas sua referência e metadados. O Java autoriza cada acesso. Definir o endpoint de áudio, testar HTTP Range, respostas 206/416 e busca no tempo. Dez ouvintes a 128 kbit/s por uma hora representam cerca de 576 MB de áudio antes de overhead. Incluir esse tráfego na próxima estimativa.

## 7. Operação e retorno à versão anterior

- Antes de trocar tráfego, registrar SHA, digest, revisão vigente, versão do schema, configuração sem valores sensíveis e resultado do ensaio. Monitorar latência, erros HTTP 5xx, reinícios, conexões MySQL e custos. Omitir tokens, senhas, corpos de autenticação e links de recuperação dos logs.
- Se a nova imagem falhar, reativar a revisão anterior e direcionar o tráfego para ela após validar compatibilidade. Rever referências de segredos separadamente. Voltar a imagem mantém o schema atual. Para falha de dados, interromper escritas e usar o procedimento de restauração aprovado antes de mudar a conexão.
- Repetir o teste de login, catálogo, painel e APK após a correção. Guardar evidência sanitizada. Conferir custo e retenção ao encerrar a janela de teste.

## Referências oficiais

- [Ambientes e sub-redes](https://learn.microsoft.com/en-us/azure/container-apps/custom-virtual-networks) · [Ingress](https://learn.microsoft.com/en-us/azure/container-apps/ingress-how-to) · [Restrições por IP](https://learn.microsoft.com/en-us/azure/container-apps/ip-restrictions)
- [Build no ACR](https://learn.microsoft.com/en-us/azure/container-registry/container-registry-quickstart-task-cli) · [Identidade para leitura de imagens](https://learn.microsoft.com/en-us/azure/container-apps/managed-identity-image-pull) · [Segredos](https://learn.microsoft.com/en-us/azure/container-apps/manage-secrets)
- [Sondas](https://learn.microsoft.com/en-us/azure/container-apps/health-probes) · [Revisões](https://learn.microsoft.com/en-us/azure/container-apps/revisions-manage) · [Domínio e certificado](https://learn.microsoft.com/en-us/azure/container-apps/custom-domains-managed-certificates) · [Orçamentos](https://learn.microsoft.com/en-us/azure/cost-management-billing/costs/tutorial-acm-create-budgets)
