# O que fica no GitHub e o que funciona no Azure?

[Mapa do servidor e sequência de validação](ARQUITETURA.md#servidor-no-azure) · [Permissões por processo](ARQUITETURA.md#permissões-e-configuração-por-processo)

**O GitHub guarda os arquivos do projeto e o histórico de mudanças.** Quando você envia uma alteração, os colegas podem ler, testar e revisar o trabalho. Para que a nova versão apareça no celular ou no site, a equipe ainda precisa preparar o programa e publicá-lo no lugar certo.

**O Azure é onde a equipe vai testar o sistema pela internet.** Essa conferência antes da apresentação se chama homologação. Em 18/12/2026, o banco MySQL já tinha respondido a consultas dentro do servidor. A página de demonstração ainda precisava ser substituída pela aplicação Java e ligada ao banco.

- Para testar em casa, abra o [guia local](ambiente/EXECUCAO_LOCAL.md) ou o [laboratório Windows](../infra/windows/README.md).
- Para ligar o banco na nuvem, confira os [horários](../infra/azure/TURNOS.md) e os [custos](../infra/azure/CUSTOS.md).
- Para montar o ambiente da equipe, consulte o [guia do Azure](../infra/azure/README.md). A publicação das aplicações vem depois dos testes locais da [primeira versão](PLANO-v0.1.0.md).

## 1. O que acontece quando alguém abre o catálogo?

1. O celular pede a lista de faixas à **API**, a parte do programa Java que atende aos pedidos. No site, o Java usa as mesmas regras para montar a página.
2. O Java confere a permissão e consulta o MySQL, o banco que guarda os títulos e os artistas. O painel do administrador também pede tudo ao Java.
3. Ao tocar uma faixa, o Java deverá conferir a permissão antes de liberar o áudio. Os arquivos ficam em uma área privada chamada Blob Storage.
4. Para entrar na conta por outra rede, o aplicativo usa uma conexão protegida, chamada HTTPS. O banco só aceita conexões pela rede privada e pelo próprio computador do banco.

```mermaid
flowchart TD
    WEB["Site"] --> JAVA["Java e API"]
    APP["Aplicativo Android"] --> JAVA
    ADM["Administrador"] -.->|Acesso a validar| PHP["Painel PHP interno"]
    PHP --> JAVA
    JAVA -.-> DB[("MySQL privado")]
    JAVA -.-> BLOB["Músicas e capas"]
    JAVA -.-> SMTP["E-mail de teste"]
```

O desenho mostra o plano. As linhas pontilhadas indicam o acesso administrativo e as integrações do Java que ainda precisam ser comprovados. A máquina do banco fica no Azure e pode funcionar com o computador da escola desligado.

## Nomes que você vai encontrar no portal

| Nome | Para que serve |
| --- | --- |
| VM | Máquina virtual, o computador alugado que executa o banco. |
| Imagem e contêiner | A imagem é o pacote com o programa e o que ele precisa para rodar. O contêiner é a execução desse pacote em um ambiente separado. |
| Container Registry (ACR) e Container Apps (ACA) | O primeiro guarda as imagens aprovadas. O segundo executa o Java e o painel PHP em contêineres separados. |
| SHA e digest | O SHA identifica uma revisão dos arquivos no GitHub. O digest identifica o conteúdo exato da imagem que a equipe vai publicar. |
| Key Vault e identidade gerenciada | O cofre guarda segredos. A identidade reconhece o programa que pede acesso, sem exigir uma senha gravada no código. |
| VNet, DNS e TLS | A VNet é a rede privada. O DNS encontra um serviço pelo nome. O TLS protege os dados em trânsito. O certificado ajuda a confirmar a identidade do servidor. |
| SMTP, WSS e HTTP Range | O primeiro envia e-mails. O segundo mantém uma conexão protegida para conversar em tempo real. O terceiro permite buscar só um trecho do áudio ao avançar a música. |
| Logs e backup | Os registros ajudam a entender as falhas. A cópia de segurança serve para recuperar os dados. |

### Referência para quem vai configurar os serviços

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

Uma réplica é uma cópia do programa em execução. A sigla vCPU mede a capacidade de processamento virtual e GiB mede memória ou espaço de armazenamento. A latência indica quanto tempo uma resposta demora a chegar.

1. Confirmar assinatura, crédito disponível, responsável pela cobrança, teto mensal em reais, região dos aplicativos e data de desligamento. Sem verba aprovada, manter [o laboratório local](ambiente/EXECUCAO_LOCAL.md).
2. Na [calculadora do Azure](https://azure.microsoft.com/pt-br/pricing/calculator/), simular horas de uso de CPU e memória das duas aplicações, ACR, logs, eventual DNS residual, Key Vault, backup, horas da VM, disco e fluxos e saída de dados. Comparar uma janela de demonstração com um mês inteiro. O registro e a infraestrutura de rede podem gerar custos mesmo com os aplicativos parados.
3. Preservar o grupo existente `rg-streaming-hml`. Usar etiquetas de ambiente, responsável e data de revisão. Em **Cost Management → Budgets**, conferir alertas existentes antes de acrescentar limites em 50%, 75%, 90% e 100%. O alerta não interrompe gastos. Definir quem encerra os recursos com autorização após preservar o que for necessário.
4. Começar com uma réplica por aplicação durante a demonstração se as sessões de navegador ainda forem locais. Como hipótese de teste, reservar 0,5 vCPU e 1 GiB para Java e 0,25 vCPU e 0,5 GiB para PHP em perfil Consumption compatível. Medir inicialização, memória, latência e erros com a concorrência esperada. Uma reinicialização ainda pode encerrar sessões. Antes de usar mais de uma cópia, teste se a pessoa continua conectada ao passar de uma cópia para outra.

## 3. Rede e banco na VM Linux

Para ler a tabela, pense na porta como o número que identifica um serviço na rede. TCP é a forma de conexão usada aqui. STARTTLS protege a comunicação com o servidor de e-mail. O Podman executa o banco em um contêiner.

| Componente | Configuração |
| --- | --- |
| Ambiente ACA | VNet existente em Brazil South, sub-rede `snet-apps` em `10.40.0.0/23` com delegação `Microsoft.App/environments`. Preservar a sub-rede antiga do banco sem usá-la. |
| Java | HTTPS externo 443. Na troca da imagem de teste pela API, ajustar destino interno para 8080 e escuta do Spring para `0.0.0.0`. |
| PHP | Manter ingresso interno. Antes da demonstração, validar um caminho administrativo autorizado até o painel. PHP consome a API e não recebe credenciais SQL. |
| MySQL | Podman sem privilégios administrativos na VM. A rede permite a porta 3306 apenas para a parte da rede usada pelos aplicativos. Como essa regra não separa Java e PHP, só o Java recebe a senha de uso do banco. Sem porta SQL pública. |
| E-mail | Provedor de teste aprovado, por exemplo TCP 587 com autenticação e STARTTLS obrigatório. Manter Mailpit local. |

### Como confirmar que o Java consegue usar o banco

O Flyway é a ferramenta que aplica, na ordem correta, os arquivos de alteração das tabelas. Cada alteração é uma migração. A primeira se chama V1. A conta usada para alterar tabelas precisa de permissões diferentes da conta que o programa usa para trabalhar no dia a dia.

1. Validar resolução DNS privada, certificado com nome correspondente e cadeia de confiança no Java. O TLS obrigatório no servidor não prova a validação de identidade no cliente.
2. A conta de execução recebe só leitura e escrita de dados. Entregar segredos à API por referência protegida. Usar identidade separada para migrations. O painel e o APK nunca recebem a senha do banco.
3. Validar Flyway sem alterar V1. Testar leitura, gravação de registro fictício e recuperação do pool de conexões após uma nova partida. Fazer backup protegido fora da VM e medir restauração em destino isolado antes da demonstração.

## 4. Preparar e publicar a imagem Java

Preparar o programa para rodar é fazer um **build**. A equipe pode fazer isso em um computador ou usar um serviço de testes automáticos (CI). Separe um ambiente de teste com Git. Use Docker para montar o pacote localmente ou a ferramenta de comandos do Azure (Azure CLI) com ACR Tasks para montá-lo no registro. A VM executa o banco em um contêiner separado. As ferramentas de desenvolvimento ficam nas estações da equipe.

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

Confira se já existe um registro aprovado. Só crie outro em um ambiente novo e autorizado. No terminal autorizado, após conferir a assinatura, o Dockerfile e o custo de build, usar a raiz do repositório. O comando abaixo envia o contexto de build e publica uma imagem. Executar somente durante a homologação autorizada.

```powershell
az account show --query "{subscription:name,id:id}" -o table
$acr = Read-Host "Nome do registro ACR aprovado"
$sha = git rev-parse HEAD
az acr build --registry $acr --image "streaming-java:$sha" ./api-java-backend
```

No portal, associe ao ACA uma identidade gerenciada com permissão de leitura de imagens adequada ao modo de autorização do registro. Se o registro libera permissões por função (RBAC), use `AcrPull`. Verifique a função correspondente se as permissões também dependerem de atributos (ABAC). Desabilite o uso cotidiano de usuário administrador do registro. Use o digest aprovado para implantar a revisão.

## 5. Como o Java encontra o banco e o serviço de e-mail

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

**Como saber se o Java está pronto para receber pedidos?** Uma sonda é um teste automático que o Azure repete para verificar o programa. Configure a porta de destino, uma sonda de inicialização com tolerância ao tempo de partida e uma sonda de vida TCP na porta 8080. Para prontidão, confira se `/actuator/health` representa as dependências certas. O estado agregado pode incluir SMTP. Evite reinicializar a aplicação por uma indisponibilidade de e-mail. Separe grupos de saúde quando necessário e exponha somente respostas sem detalhes internos.

Durante a primeira implantação obtenha a URL HTTPS gerada pelo ACA e confirme `APP_PUBLIC_BASE_URL` antes de testar e-mail. Valide HTTP 200 e `UP` em `/actuator/health`, login, refresh, catálogo e 401/403. Mesmo com o serviço ativo, faça um login e consulte o catálogo.

## 6. Como testar o painel e o aplicativo Android

O APK é o arquivo usado para instalar o aplicativo no Android. O painel roda no servidor. Cada administrador deve entrar com sua própria conta.

1. Após #18, preparar imagem própria do painel com PHP compatível com `composer.json`, servidor Apache ou equivalente, extensões exigidas, certificados confiáveis e `composer install --no-dev --optimize-autoloader` usando lock revisado. O document root aponta para `public/`. Rotas não estáticas chegam a `public/index.php`. Excluir .env, uploads e configuração privada da imagem.
2. Em outro Container App, configurar `STREAMING_API_BASE_URL=https://<host-java>/api/v1/`. Não definir token global. O login individual fornece os tokens usados no servidor PHP. Usar cookies Secure, HttpOnly e SameSite adequado. Confirmar proteção de páginas privadas, CSRF e consulta ADMIN, além da restrição do ingresso.
3. O build de homologação Android recebe `https://<host-java>/api/v1`. A constante no código inicial precisa ser substituída em #17. Nenhum segredo do Azure vai para o APK. Testar login e catálogo via dados móveis com Wi-Fi desligado. O painel com ingresso interno exige um caminho administrativo aprovado no ambiente dos aplicativos. O Wi-Fi da escola, por si só, não dá acesso.
4. Para um endereço próprio, registrar ou usar um domínio autorizado. Em **Custom domains**, adicionar o host `www`, configurar CNAME e TXT conforme o portal e vincular um certificado HTTPS compatível. Validar DNS, links de e-mail e configurações dos clientes. Ter URL pública não garante indexação em mecanismos de busca.
5. Depois da fundação, subir uma faixa autorizada para Blob privado e guardar no MySQL apenas sua referência e metadados. O Java autoriza cada acesso. Definir o endpoint de áudio, testar HTTP Range, respostas 206/416 e busca no tempo. Dez ouvintes a 128 kbit/s por uma hora representam cerca de 576 MB de áudio sem contar os dados extras necessários para a transmissão. Incluir esse tráfego na próxima estimativa.

## 7. Operação e retorno à versão anterior

- Antes de trocar tráfego, registrar SHA, digest, revisão vigente, versão do schema, configuração sem valores sensíveis e resultado do ensaio. Monitorar latência, erros HTTP 5xx, reinícios, conexões MySQL e custos. Omitir tokens, senhas, corpos de autenticação e links de recuperação dos logs.
- Se a nova imagem falhar, reativar a revisão anterior e direcionar o tráfego para ela após validar compatibilidade. Rever referências de segredos separadamente. Voltar a imagem mantém o schema atual. Para falha de dados, interromper escritas e usar o procedimento de restauração aprovado antes de mudar a conexão.
- Repetir o teste de login, catálogo, painel e APK após a correção. Guardar evidência sanitizada. Conferir custo e retenção ao encerrar a janela de teste.

## Referências oficiais

- [Ambientes e sub-redes](https://learn.microsoft.com/en-us/azure/container-apps/custom-virtual-networks) · [Ingress](https://learn.microsoft.com/en-us/azure/container-apps/ingress-how-to) · [Restrições por IP](https://learn.microsoft.com/en-us/azure/container-apps/ip-restrictions)
- [Build no ACR](https://learn.microsoft.com/en-us/azure/container-registry/container-registry-quickstart-task-cli) · [Identidade para leitura de imagens](https://learn.microsoft.com/en-us/azure/container-apps/managed-identity-image-pull) · [Segredos](https://learn.microsoft.com/en-us/azure/container-apps/manage-secrets)
- [Sondas](https://learn.microsoft.com/en-us/azure/container-apps/health-probes) · [Revisões](https://learn.microsoft.com/en-us/azure/container-apps/revisions-manage) · [Domínio e certificado](https://learn.microsoft.com/en-us/azure/container-apps/custom-domains-managed-certificates) · [Orçamentos](https://learn.microsoft.com/en-us/azure/cost-management-billing/costs/tutorial-acm-create-budgets)
