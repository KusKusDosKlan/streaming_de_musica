# Streaming de música

Plataforma de streaming para web e Android com catálogo compartilhado, painel administrativo em PHP e uma API Java que centraliza as regras de acesso.

**Em desenvolvimento · v0.1.0**

A próxima entrega é validar contas e catálogo em ambiente local. A reprodução de áudio entra na v0.2.0.

[Guia de instalação](docs/ambiente/EXECUCAO_LOCAL.md) · [Arquitetura](docs/ARQUITETURA.md) · [Contrato da API](docs/api/COMUNICACAO_API_v0.1.0.md) · [Issues](https://github.com/KusKusDosKlan/streaming_de_musica/issues) · [Milestones](https://github.com/KusKusDosKlan/streaming_de_musica/milestones)

## Sumário

| Projeto e arquitetura | Desenvolvimento e operação |
| --- | --- |
| [![](docs/icones/sobre.svg) Sobre o projeto](#sobre-o-projeto) | [![](docs/icones/api.svg) Principais endpoints da API](#principais-endpoints-da-api) |
| [![](docs/icones/problema.svg) Problema e motivação](#problema-e-motivação) | [![](docs/icones/seguranca.svg) Segurança do sistema](#segurança-do-sistema) |
| [![](docs/icones/solucao.svg) Proposta de solução](#proposta-de-solução) | [![](docs/icones/estrutura.svg) Estrutura do repositório](#estrutura-do-repositório) |
| [![](docs/icones/estado.svg) Estado atual](#estado-atual) | [![](docs/icones/execucao.svg) Como executar o projeto](#como-executar-o-projeto) |
| [![](docs/icones/versoes.svg) Principais funcionalidades e versões](#principais-funcionalidades-e-versões) | [![](docs/icones/ambiente.svg) Variáveis de ambiente](#variáveis-de-ambiente) |
| [![](docs/icones/arquitetura.svg) Arquitetura do sistema](#arquitetura-do-sistema) | [![](docs/icones/testes.svg) Testes e validação](#testes-e-validação) |
| [![](docs/icones/tecnologias.svg) Tecnologias utilizadas](#tecnologias-utilizadas) |  |

## Sobre o projeto

O projeto acadêmico reúne três experiências. O ouvinte poderá explorar o catálogo pelo navegador, baixar músicas no Android e ouvir com outras pessoas em uma sessão **Jam**. Quem administra o catálogo usará um painel interno para publicar faixas e acompanhar reproduções.

A equipe de seis integrantes tem como meta demonstrar o sistema no Azure em **3 de fevereiro de 2027**, com contas fictícias e músicas próprias ou autorizadas.

## Problema e motivação

Quando um administrador corrige o nome de um álbum, a mudança precisa chegar ao site e ao celular. Se alguém ouvir uma faixa sem internet, o histórico deve registrar a reprodução uma única vez quando a conexão voltar. Esses dois casos exigem regras comuns para publicar, consultar e sincronizar dados.

## Proposta de solução

O Java concentra as permissões e as regras do catálogo. O site usa essas regras ao montar as páginas com Thymeleaf. O Android e o painel PHP acessam a mesma aplicação pela API. Cada faixa tem um identificador que liga os dados do MySQL ao arquivo de áudio privado.

## Estado atual

A tabela resume o que a equipe registrou em `develop` e nos testes de homologação até **22/12/2026**.

| Frente | O que já existe | Próxima validação |
| --- | --- | --- |
| API e web | Projeto Spring Boot, configuração de segurança, templates, primeira migração do banco e [21 operações especificadas](https://github.com/KusKusDosKlan/streaming_de_musica/issues/6). | [Iniciar em duas máquinas](https://github.com/KusKusDosKlan/streaming_de_musica/issues/7), completar persistência, autenticação, catálogo e telas. |
| Painel | Página inicial estática, dependências e configuração do cliente HTTP. | [Implementar login individual e integração com a API](https://github.com/KusKusDosKlan/streaming_de_musica/issues/18) após o aceite do Java. |
| Android | Telas e cliente HTTP iniciais em TypeScript. | [Gerar o projeto nativo e testar login e catálogo](https://github.com/KusKusDosKlan/streaming_de_musica/issues/17). Ainda não há APK executável a partir dessa estrutura. |
| Azure | Banco de homologação, página de demonstração com HTTPS e [registros dos turnos da VM](https://github.com/KusKusDosKlan/streaming_de_musica/issues/46). | [Publicar as aplicações](https://github.com/KusKusDosKlan/streaming_de_musica/issues/47), confirmar a reconexão ao banco e [testar em redes distintas](https://github.com/KusKusDosKlan/streaming_de_musica/issues/49). |
| Integração contínua | [PR #75](https://github.com/KusKusDosKlan/streaming_de_musica/pull/75) integrada. No SHA [88b745a](https://github.com/KusKusDosKlan/streaming_de_musica/commit/88b745a8c9514334c2d2ab56ae4387b7591116ea), [CI](https://github.com/KusKusDosKlan/streaming_de_musica/actions/runs/50658704977) aprovou build Java, conexão MySQL e SMTP, sintaxe PHP e documentação. Mobile: somente manifesto. | A [CI de d95040c](https://github.com/KusKusDosKlan/streaming_de_musica/actions/runs/51183212239) já inclui a [dependência WebSocket](https://github.com/KusKusDosKlan/streaming_de_musica/pull/73). Concluir a preparação Android e conferir os checks obrigatórios na [#20](https://github.com/KusKusDosKlan/streaming_de_musica/issues/20). |
| Recuperação | [Ensaio isolado com MySQL 8.4](https://github.com/KusKusDosKlan/streaming_de_musica/issues/48) restaurou dados fictícios e conferiu áudio sintético em 9,24 s em 19/12. A [PR #76](https://github.com/KusKusDosKlan/streaming_de_musica/pull/76) integrou a validação do áudio antes de criar o destino. | Validar cópia externa protegida, reprodução pelo aplicativo e tempo de reversão da versão. |

> Na [verificação de 19/12](https://github.com/KusKusDosKlan/streaming_de_musica/issues/47), o endereço público do Azure exibia a página padrão da Microsoft. A publicação da aplicação e a reprodução de músicas continuam pendentes.

## Principais funcionalidades e versões

As datas são metas de 2027. Cada versão aponta para as respectivas tarefas e critérios de aceite.

| Versão | Meta | Entrega prevista |
| --- | --- | --- |
| [v0.1.0](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/1) | 08/01 | Cadastro, confirmação de e-mail, login, renovação, saída, recuperação de senha, catálogo paginado, administração de artistas e álbuns pela API, integração dos três clientes e testes automatizados. |
| [v0.2.0](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/2) | 11/01 | Player web e Android, fila no celular, avanço por trechos de áudio e histórico compartilhado. |
| [v0.3.0](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/3) | 14/01 | Telas administrativas de artistas e álbuns, envio de áudio e capas, publicação de faixas e relatórios. |
| [v0.4.0](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/4) | 16/01 | Download autenticado, reprodução em modo avião, remoção de cópias e sincronização após reconexão. |
| [v0.5.0](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/5) | 19/01 | Busca, biblioteca, playlists, chat com compartilhamento, Jam sincronizada e simulação local de pagamento. |
| [v0.6.0](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/6) | 20/01 | Aplicações integradas no Azure, teste por rede externa, backup, restauração e reversão de versão. |
| [v1.0.0](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/7) | 02/02 | Regressão a partir de 21/01, acessibilidade, correções, versão candidata até 30/01, APK testado e ensaio da apresentação de 03/02. |

O [escopo do projeto](docs/ESCOPO_DO_PROJETO.md) prevê downloads privados sem licença temporal. A simulação de pagamento usa dados fictícios, sem cobrança, coleta de dados bancários ou alteração de permissões.

## Arquitetura do sistema

O diagrama mostra a arquitetura definida para a homologação no **Azure**. As integrações pendentes estão indicadas no [estado atual](#estado-atual).

```mermaid
flowchart TD
    Web["Navegador"] -->|HTTPS| MVC["Site Thymeleaf"]
    Android["App Android"] -->|HTTPS| API["API REST"]
    Admin["Administrador"] -.->|Acesso a validar| PHP["Painel PHP interno"]
    PHP -->|HTTPS| API
    Web <-->|WSS| WS["Chat e Jam"]
    Android <-->|WSS| WS
    subgraph Java["Aplicação Java · Spring Boot"]
        MVC --> Core["Serviços e permissões"]
        API --> Core
        WS --> Core
    end
    Core --> DB[("MySQL privado")]
    Core --> Blob["Blob Storage · áudio e capas"]
    Core --> Mail["SMTP de teste"]
```

Na Jam, o WebSocket seguro (WSS) sincroniza fila, posição e comandos. Cada aparelho solicita os trechos de áudio por HTTPS com `Range`. O painel e o Android não recebem credenciais do MySQL.

**Servidor em Brazil South.** Os dois aplicativos do Azure Container Apps ainda precisam receber as imagens do projeto. O Java deve atender o site e o Android por HTTPS. O painel PHP fica interno e precisa de um caminho autorizado para o administrador. O MySQL 8.4 roda em uma VM Linux privada, com turnos independentes dos aplicativos. O código e os testes da CI ficam no GitHub.

[Arquitetura e fluxos de dados](docs/ARQUITETURA.md) · [Mapa do servidor](docs/ARQUITETURA.md#servidor-no-azure) · [Ordem de publicação](docs/ARQUITETURA.md#ordem-de-publicação-e-aceite) · [Recuperação](docs/ARQUITETURA.md#backup-e-reversão) · [Operação no Azure](infra/azure/README.md) · [Turnos da VM](infra/azure/TURNOS.md) · [Custos](infra/azure/CUSTOS.md)

## Tecnologias utilizadas

### Aplicações e dependências declaradas

Os arquivos de cada módulo indicam as dependências atuais. O [estado atual](#estado-atual) mostra quais fluxos já foram testados.

| Componente | Tecnologias | Referência |
| --- | --- | --- |
| API Java | Java 17, Spring Boot 3.5.16, Spring MVC, Spring Security, Spring WebSocket, Bean Validation, Spring Mail e Actuator | [pom.xml](api-java-backend/pom.xml) |
| Site | Thymeleaf, HTML, CSS e JavaScript | [Página inicial](api-java-backend/src/main/resources/templates/index.html) |
| Persistência | MySQL 8.x, MySQL Connector/J, Spring Data JPA com Hibernate e Flyway | [Migração inicial](api-java-backend/src/main/resources/db/migration/V1__create_tables.sql) |
| Painel administrativo | PHP 8.2+, Composer 2 e Guzzle para chamadas HTTP | [composer.json](admin-panel-php/composer.json) |
| Android | React Native 0.87.0, React 19.2.0, TypeScript e Axios. A compatibilidade nativa ainda precisa ser validada. | [package.json](mobile-app-reactnative/package.json) |
| Testes Java | Spring Boot Test, JUnit Jupiter e Spring Security Test | [Teste inicial](api-java-backend/src/test/java/com/IEGP3/streamingApp/StreamingAppApplicationTests.java) |

### Recursos planejados

| Recurso | Tecnologia e finalidade |
| --- | --- |
| Contas · v0.1.0 | Sessão e proteção CSRF na web, BCrypt para senhas e JWT de acesso para a API REST com JSON. O token de renovação será opaco. Consulte as [decisões de segurança](docs/api/DECISOES_DA_EQUIPE.md). |
| Áudio · v0.2.0 | A API usará [HTTP Range](https://github.com/KusKusDosKlan/streaming_de_musica/issues/30) para entregar trechos da faixa por HTTPS. Isso permite avançar na música sem baixar o arquivo inteiro. |
| Chat e Jam · v0.5.0 | O servidor Java usará **Spring WebSocket** para enviar e receber eventos por WebSocket seguro (WSS). O [chat](https://github.com/KusKusDosKlan/streaming_de_musica/issues/43) enviará mensagens e referências a músicas e playlists. A [Jam](https://github.com/KusKusDosKlan/streaming_de_musica/issues/45) sincronizará fila, posição e comandos. Cada aparelho buscará o áudio por HTTPS. |

A API declara o [starter do Spring Boot para WebSocket](https://docs.spring.io/spring-boot/3.5/reference/messaging/websockets.html) (`spring-boot-starter-websocket`) no [pom.xml](api-java-backend/pom.xml). A implementação dos canais de chat e Jam ainda depende da definição dos eventos, da autenticação da conexão e do comportamento após uma queda de rede.

**Escolhas em aberto** — a biblioteca de [JWT](https://github.com/KusKusDosKlan/streaming_de_musica/issues/11) e, no Android, o [player nativo](mobile-app-reactnative/src/services/audioPlayer.ts), a [persistência offline](mobile-app-reactnative/src/database/localSchema.ts) e o [armazenamento seguro de tokens](mobile-app-reactnative/README.md).

### Desenvolvimento e infraestrutura

| Área | Ferramentas e serviços |
| --- | --- |
| Ambiente local | Git, Maven 3.9.x recomendado, Mailpit para SMTP de teste e Docker opcional para MySQL e Mailpit. Veja o [guia de execução](docs/ambiente/EXECUCAO_LOCAL.md). |
| Android | Node.js, npm, Android Studio, Android SDK e Gradle. As versões compatíveis serão validadas na [preparação do projeto nativo](https://github.com/KusKusDosKlan/streaming_de_musica/issues/17). |
| Integração contínua | O [GitHub Actions](docs/CI.md) verifica a API com MySQL temporário, o painel PHP, o manifesto mobile e a documentação. A análise de tipos depende do `package-lock.json` da [preparação Android](https://github.com/KusKusDosKlan/streaming_de_musica/issues/17). |
| Homologação no Azure | Container Apps, Container Registry, Blob Storage, Key Vault, rede virtual e Log Analytics no [modelo Bicep](infra/azure/servicos.bicep). O [MySQL 8.4](infra/azure/README.md) roda em uma VM Linux com Podman. |
| Operação | Azure Monitor, Logic Apps para os [turnos da VM](infra/azure/TURNOS.md), Azure CLI, Bash e Python para verificações e [ensaios de recuperação](infra/azure/RECUPERACAO.md). |

## Principais endpoints da API

**Configurado hoje** — `GET /actuator/health` é a única rota liberada pelo [Spring Security](api-java-backend/src/main/java/com/IEGP3/streamingApp/config/SecurityConfig.java). Com as dependências saudáveis, espera-se HTTP `200` e `{"status":"UP"}`.

**Contrato da v0.1.0** — as 21 operações abaixo ainda dependem de implementação e testes. Acrescente o prefixo `/api/v1` a cada caminho da tabela. Por exemplo, a primeira página do catálogo será `GET /api/v1/tracks?page=0&size=20`.

| Finalidade | Método | Caminhos |
| --- | --- | --- |
| Cadastro e confirmação | `POST` | `/auth/register`, `/auth/verify-email` |
| Acesso e saída | `POST` | `/auth/login`, `/auth/refresh`, `/auth/logout` |
| Recuperação de senha | `POST` | `/auth/forgot-password`, `/auth/reset-password` |
| Catálogo | `GET` | `/tracks`, `/tracks/{id}`, `/artists/{id}`, `/albums/{id}` |
| Listar ou criar | `GET`, `POST` | `/admin/artists`, `/admin/albums` |
| Consultar, alterar ou remover | `GET`, `PUT`, `DELETE` | `/admin/artists/{id}`, `/admin/albums/{id}` |

Consulte os [exemplos de requisição, resposta e erro](docs/api/COMUNICACAO_API_v0.1.0.md). A consulta de uma faixa devolve metadados. A [transmissão do áudio](https://github.com/KusKusDosKlan/streaming_de_musica/issues/30) pertence à v0.2.0.

## Segurança do sistema

A configuração inicial bloqueia as rotas de negócio. As [regras de acesso](docs/api/DECISOES_DA_EQUIPE.md) definem o comportamento a implementar e testar.

- **Contas** — cadastro público como `USER`, confirmação de e-mail, senhas com BCrypt e operações administrativas restritas a `ADMIN`.
- **API** — JWT de acesso por 10 minutos e token de renovação de uso único por 24 horas. O logout revoga a renovação. Um JWT já emitido pode valer até a expiração original.
- **Clientes** — sessão web com proteção CSRF, tokens do painel na sessão PHP do servidor e renovação do Android em armazenamento seguro.
- **Dados** — mantenha credenciais fora do Git e dos logs. Use contas fictícias em testes e preserve o acesso privado ao banco e às mídias.

## Estrutura do repositório

| Caminho | Conteúdo |
| --- | --- |
| [api-java-backend/](api-java-backend/) | API, código Java, páginas Thymeleaf, configuração, migrações e testes. |
| [admin-panel-php/](admin-panel-php/) | Estrutura MVC do painel. O servidor web deve expor somente `public/`. |
| [mobile-app-reactnative/](mobile-app-reactnative/) | Telas, cliente HTTP, estado e serviços do aplicativo. |
| [docs/](docs/) | Arquitetura, escopo, contratos da API, guias de instalação e colaboração. |
| [infra/azure/](infra/azure/) | Modelos Bicep, scripts, testes e procedimentos de recuperação. |
| [infra/windows/](infra/windows/) | Configuração do MySQL para o laboratório local. |
| [.github/](.github/) | Modelos de issues e PRs e responsáveis pela revisão. |

## Como executar o projeto

Use o **PowerShell**. Para testar a estrutura atual, bastam os serviços locais. A VM do Azure pode ficar desligada.

### 1. Obtenha o código e prepare os serviços

```powershell
git clone --branch develop https://github.com/KusKusDosKlan/streaming_de_musica.git
Set-Location streaming_de_musica
```

Instale JDK 17 e Maven. Siga as etapas 1 a 3 do [guia local](docs/ambiente/EXECUCAO_LOCAL.md) para iniciar MySQL e Mailpit, configurar as variáveis e entrar em `api-java-backend`. O guia cobre [MySQL no Windows](infra/windows/README.md) na porta `3306` ou Docker na `3307`. A caixa de teste abre em [Mailpit](http://127.0.0.1:8025).

### 2. Inicie a API

Na mesma janela, dentro de `api-java-backend`, execute os comandos do fim da etapa 3 uma vez. Inicie o servidor somente se a verificação passar.

```powershell
mvn clean verify
mvn spring-boot:run
```

Em outra janela, confira a resposta do serviço.

```powershell
Invoke-RestMethod http://127.0.0.1:8080/actuator/health
```

Procure `UP`. Se a aplicação não iniciar, confira a conexão com o MySQL, o histórico do Flyway e o serviço SMTP.

### 3. Confira o painel PHP

Na segunda janela, a partir da raiz do repositório, use PHP 8.2+ e Composer 2.

```powershell
Set-Location admin-panel-php
$env:STREAMING_API_BASE_URL = "http://127.0.0.1:8080/api/v1/"
composer install
composer check-platform-reqs
php -S 127.0.0.1:8000 -t public
```

Abra [o painel local](http://127.0.0.1:8000). A página inicial deve exibir “Painel administrativo — estrutura inicial”.

### 4. Prepare o Android

O [cliente Axios](mobile-app-reactnative/src/api/apiClient.ts) aponta para `http://10.0.2.2:8080/api/v1` no emulador. A [etapa de configuração nativa](https://github.com/KusKusDosKlan/streaming_de_musica/issues/17) precisa ser concluída antes de executar `npm run android`. Consulte o [guia mobile](mobile-app-reactnative/README.md) para acompanhar a preparação.

## Variáveis de ambiente

Configure as variáveis no terminal ou na IDE que inicia cada processo. O Spring não carrega o arquivo `.env` automaticamente.

| Componente | Variáveis | Uso |
| --- | --- | --- |
| Spring | `SPRING_PROFILES_ACTIVE`, `SERVER_ADDRESS`, `SERVER_PORT` | Perfil `dev`, endereço `127.0.0.1` e porta `8080` no teste local. |
| MySQL | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | URL JDBC, usuário e senha da base de desenvolvimento. |
| E-mail | `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` | Mailpit local em `127.0.0.1:1025`, sem credenciais. |
| SMTP | `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS` | Ambos `false` no teste local com Mailpit. |
| Aplicação | `APP_PUBLIC_BASE_URL`, `STORAGE_AUDIO_DIR`, `JWT_SECRET` | Endereço público, diretório de áudio local e chave reservada para autenticação. Gere a chave localmente. |
| PHP | `STREAMING_API_BASE_URL`, `STREAMING_ADMIN_API_TOKEN` | Base da API e token provisório. Deixe o token vazio para a página estática. A integração adotará login individual. |
| Android | `API_BASE_URL` | O exemplo descreve a configuração futura. Hoje a URL é uma constante no cliente Axios. |

[Configuração Spring](api-java-backend/src/main/resources/application.yml) · [Exemplo Java](api-java-backend/.env.example) · [Configuração PHP](admin-panel-php/config/api.php) · [Exemplo Android](mobile-app-reactnative/.env.example)

## Testes e validação

| Verificação | Evidência esperada |
| --- | --- |
| [Ambiente local](https://github.com/KusKusDosKlan/streaming_de_musica/issues/7) | Repetir em dois computadores o build Java, o `health`, as migrações, o acesso ao Mailpit e a página PHP. |
| [Integração contínua](docs/CI.md) | Conferir os resultados por SHA na aba Checks. A CI da #75 é anterior à integração da #73 e não substitui a execução local em duas máquinas nem os testes funcionais. |
| [Aceite da v0.1.0](https://github.com/KusKusDosKlan/streaming_de_musica/issues/21) | Criar e confirmar uma conta, entrar na web e no Android, consultar o mesmo catálogo e verificar permissões no painel. |
| [Recuperação](infra/azure/RECUPERACAO.md) | Restaurar em ambiente isolado, comparar os dados e testar o áudio sem sobrescrever a base ativa. |
| [Ensaio final](https://github.com/KusKusDosKlan/streaming_de_musica/issues/54) | Testar APK e navegador em redes diferentes, com duas contas, incluindo reprodução offline, reconexão e Jam. |

[Plano da v0.1.0](docs/PLANO-v0.1.0.md) · [Fluxo da equipe](docs/FLUXO-DE-EQUIPE.md) · [Voltar ao sumário](#sumário)
