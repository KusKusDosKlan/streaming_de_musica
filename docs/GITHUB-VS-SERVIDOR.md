# Homologação no Azure

O aceite local da [v0.1.0](PLANO-v0.1.0.md) antecede a publicação das aplicações. A infraestrutura de banco e os fluxos de homologação estão no Azure. A integração da API ainda precisa ser comprovada.

A homologação usa MySQL 8.4 na VM Linux em Brazil South. O [laboratório no Windows](../infra/windows/README.md) continua opcional. O Azure independe do PC. Consulte o [guia de infraestrutura](../infra/azure/README.md) e os [turnos](../infra/azure/TURNOS.md).

## 1. Caminho previsto para a homologação

```mermaid
flowchart TD
    WEB[Navegador] -->|HTTPS| JAVA[Container Apps · Java e Thymeleaf]
    APP[Android] -->|HTTPS| JAVA
    ADM[Administrador] -->|HTTPS restrito| PHP[Container Apps · PHP]
    PHP -->|API com token individual| JAVA
    JAVA -.->|MySQL privado com TLS| DB[(MySQL 8.4 na VM)]
    FLUXO[Logic Apps] -->|Iniciar ou desalocar| VM[VM Linux]
    VM --- DB
    JAVA --> SMTP[SMTP de homologação]
    JAVA -. versão futura .-> BLOB[Blob privado]
```

As linhas pontilhadas destacam integrações pendentes. A página de teste não consulta o banco. Os fluxos operam a energia da VM, sem acessar o MySQL.

O projeto e o histórico ficam no GitHub. O Azure Container Registry (ACR) armazena imagens aprovadas. O Azure Container Apps (ACA) executa cada serviço em um contêiner Linux separado. O APK roda no Android. Após o deploy, o domínio do aplicativo Java atenderá site e API. O site usa páginas do Thymeleaf e o Android usa o prefixo `/api/v1`.

| Item | Onde fica | Quem utiliza |
| --- | --- | --- |
| Fontes, migrations, manifests, locks e modelos sanitizados | Repositório | Equipe e CI |
| JAR + Java 17 e imagem PHP com dependências Composer | ACR, identificados pelo SHA e pelo digest da imagem | ACA obtém as imagens usando identidade gerenciada |
| Chaves, senhas e configuração privada | Key Vault com referências no ACA ou segredos do próprio ACA | Cada aplicação recebe apenas os valores necessários |
| Contas e metadados | MySQL 8.4 na VM Linux | Java e rotina autorizada de migração |
| Logs operacionais e alertas | Azure Monitor e destino de logs escolhido | Responsáveis com acesso limitado |
| Backup e dados restaurados | Cópia protegida fora da VM e instância de restauração isolada | Titular e suplente autorizados |
| Faixas e capas privadas | Blob Storage privado em versão posterior | Java autoriza o acesso. O Git e o disco temporário do contêiner não guardam a biblioteca. |

## 2. Antes de contratar serviços

1. Confirmar assinatura, crédito disponível, responsável pela cobrança, teto mensal em reais, região dos aplicativos e data de desligamento. Sem verba aprovada, manter [o laboratório local](ambiente/EXECUCAO_LOCAL.md).
2. Na [calculadora do Azure](https://azure.microsoft.com/pt-br/pricing/calculator/), simular horas de uso de CPU e memória das duas aplicações, ACR, logs, eventual DNS residual, Key Vault, backup, horas da VM, disco e fluxos e saída de dados. Comparar uma janela de demonstração com um mês inteiro. O registro e a infraestrutura de rede podem gerar custos mesmo com os aplicativos parados.
3. Preservar o grupo existente `rg-streaming-hml`. Usar etiquetas de ambiente, responsável e data de revisão. Em **Cost Management → Budgets**, conferir alertas existentes antes de acrescentar limites em 50%, 75%, 90% e 100%. O alerta não interrompe gastos. Definir quem encerra os recursos com autorização após preservar o que for necessário.
4. Começar com uma réplica por aplicação durante a demonstração se as sessões de navegador ainda forem locais. Como hipótese de teste, reservar 0,5 vCPU e 1 GiB para Java e 0,25 vCPU e 0,5 GiB para PHP em perfil Consumption compatível. Medir inicialização, memória, latência e erros com a concorrência esperada. Uma reinicialização ainda pode encerrar sessões. Antes de escalar horizontalmente, implementar e testar sessões compartilhadas ou outra estratégia adequada.

## 3. Rede e banco na VM Linux

| Componente | Configuração |
| --- | --- |
| Ambiente ACA | VNet existente em Brazil South, sub-rede `snet-apps` em `10.40.0.0/23` com delegação `Microsoft.App/environments`. Preservar a sub-rede antiga do banco sem usá-la. |
| Java | HTTPS externo 443. Na troca da imagem de teste pela API, ajustar destino interno para 8080 e escuta do Spring para `0.0.0.0`. |
| PHP | Manter ingresso interno. Antes da demonstração, validar um caminho administrativo autorizado até o painel. PHP consome a API e não recebe credenciais SQL. |
| MySQL | Podman sem privilégios administrativos na VM. A interface só admite TCP 3306 da sub-rede de aplicativos. Sem porta SQL pública. |
| E-mail | Provedor de teste aprovado, por exemplo TCP 587 com autenticação e STARTTLS obrigatório. Manter Mailpit local. |

### Integração pendente da API

1. Validar resolução DNS privada, certificado com nome correspondente e cadeia de confiança no Java. O TLS obrigatório no servidor não prova a validação de identidade no cliente.
2. A conta de execução recebe só leitura e escrita de dados. Entregar segredos à API por referência protegida. Usar identidade separada para migrations. O painel e o APK nunca recebem a senha do banco.
3. Validar Flyway sem alterar V1. Testar leitura, gravação de registro fictício e recuperação do pool de conexões após uma nova partida. Fazer backup protegido fora da VM e medir restauração em destino isolado antes da demonstração.

## 4. Preparar e publicar a imagem Java

A estação de build ou o CI precisa de Git, Docker para build local ou Azure CLI com ACR Tasks, e ambiente de teste. No Azure, o runtime já faz parte da imagem. A VM executa o banco em um contêiner separado. As ferramentas de desenvolvimento ficam nas estações da equipe.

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
| `DB_URL` | Após validar o certificado. Modelo `jdbc:mysql://<dns-privado-validado>:3306/streaming?sslMode=VERIFY_IDENTITY&serverTimezone=UTC`. Configurar a CA de confiança no Java. |
| `DB_USERNAME`, `DB_PASSWORD` | Conta limitada da aplicação e senha por referência. O perfil atual usa essas credenciais também para Flyway se nada for alterado. |
| `SPRING_FLYWAY_ENABLED` | `false` **somente quando** a etapa de migração separada tiver sido executada e conferida. Manter validação do Hibernate. |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP de homologação autorizado, porta do provedor e conta restrita. Vincular a senha a segredo. No perfil prod a autenticação e o STARTTLS estão habilitados. Confirmar exigência de STARTTLS e validação do certificado no cliente. |
| `APP_PUBLIC_BASE_URL` | Origem HTTPS do Java sem o sufixo da API. Atualizar ao vincular domínio e testar links de conta. |
| `JWT_SECRET` | Segredo exclusivo deste ambiente com tamanho e formato validados pela biblioteca usada em #11. |
| `STORAGE_AUDIO_DIR` | `/tmp/streaming-audio` apenas para satisfazer a configuração atual. Não gravar mídia persistente nesse caminho. |

**Migração recomendada.** Preparar uma rotina autorizada de Flyway dentro da rede privada do Azure, com acesso à base de homologação. Entregar à rotina as migrations versionadas do mesmo SHA e as credenciais de migração separadas. Rodar `validate`, `migrate` e conferir `flyway_schema_history`. Se falhar, interromper a publicação. Em seguida iniciar o Java com Flyway desativado e credencial de execução. O procedimento ainda precisa ser implementado. Localmente o projeto continua com Flyway na inicialização. Não retirar a permissão de migração sem preparar uma dessas estratégias.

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
