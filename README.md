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
| [![](docs/icones/tecnologias.svg) Tecnologias utilizadas](#tecnologias-utilizadas) | [![](docs/icones/contribuir.svg) Como contribuir](#como-contribuir) |

## Sobre o projeto

O projeto acadêmico reúne três experiências. O ouvinte poderá explorar o catálogo pelo navegador, baixar músicas no Android e ouvir com outras pessoas em uma sessão **Jam**. Quem administra o catálogo usará um painel interno para publicar faixas e acompanhar reproduções.

A equipe de seis integrantes tem como meta demonstrar o sistema no Azure em **3 de fevereiro de 2027**, com contas fictícias e músicas próprias ou autorizadas.

## Problema e motivação

Quando um administrador corrige o nome de um álbum, a mudança precisa chegar ao site e ao celular. Se alguém ouvir uma faixa sem internet, o histórico deve registrar a reprodução uma única vez quando a conexão voltar. Esses dois casos exigem regras comuns para publicar, consultar e sincronizar dados.

## Proposta de solução

O Java concentra as permissões e as regras do catálogo. O site usa essas regras ao montar as páginas com Thymeleaf. O Android e o painel PHP acessam a mesma aplicação pela API. Cada faixa tem um identificador que liga os dados do MySQL ao arquivo de áudio privado.

## Estado atual

A tabela resume o que a equipe registrou em `develop` e nos testes de homologação até **19/12/2026**.

| Frente | O que já existe | Próxima validação |
| --- | --- | --- |
| API e web | Projeto Spring Boot, configuração de segurança, templates, primeira migração do banco e [21 operações especificadas](https://github.com/KusKusDosKlan/streaming_de_musica/issues/6). | [Iniciar em duas máquinas](https://github.com/KusKusDosKlan/streaming_de_musica/issues/7), completar persistência, autenticação, catálogo e telas. |
| Painel | Página inicial estática, dependências e configuração do cliente HTTP. | [Implementar login individual e integração com a API](https://github.com/KusKusDosKlan/streaming_de_musica/issues/18) após o aceite do Java. |
| Android | Telas e cliente HTTP iniciais em TypeScript. | [Gerar o projeto nativo e testar login e catálogo](https://github.com/KusKusDosKlan/streaming_de_musica/issues/17). Ainda não há APK executável a partir dessa estrutura. |
| Azure | Banco de homologação, página de demonstração com HTTPS e [registros dos turnos da VM](https://github.com/KusKusDosKlan/streaming_de_musica/issues/46). | [Publicar as aplicações](https://github.com/KusKusDosKlan/streaming_de_musica/issues/47), confirmar a reconexão ao banco e [testar em redes distintas](https://github.com/KusKusDosKlan/streaming_de_musica/issues/49). |
| Recuperação | [Ensaio isolado com MySQL 8.4](https://github.com/KusKusDosKlan/streaming_de_musica/issues/48) restaurou dados fictícios e conferiu áudio sintético em 9,24 s. | Validar cópia externa protegida, reprodução pelo aplicativo e tempo de reversão da versão. |

> Na última verificação, o endereço público do Azure exibia a página padrão da Microsoft. A publicação da aplicação e a reprodução de músicas continuam pendentes.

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
    Admin["Administrador"] --> PHP["Painel PHP interno"]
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

[Arquitetura e fluxos de dados](docs/ARQUITETURA.md) · [Operação no Azure](infra/azure/README.md) · [Turnos da VM](infra/azure/TURNOS.md) · [Custos](infra/azure/CUSTOS.md)

## Tecnologias utilizadas

| Componente | Tecnologias e referência |
| --- | --- |
| API e site | Java 17, Spring Boot 3.5.16, Spring Security, Thymeleaf, Spring Data JPA, Actuator e Spring Mail · [pom.xml](api-java-backend/pom.xml) |
| Dados | MySQL 8.x e Flyway · [migração inicial](api-java-backend/src/main/resources/db/migration/V1__create_tables.sql) |
| Administração | PHP 8.2+, Composer 2 e Guzzle · [composer.json](admin-panel-php/composer.json) |
| Android | React Native 0.87.0, React 19.2.0, TypeScript e Axios · [versões declaradas](mobile-app-reactnative/package.json), ainda sujeitas à validação nativa |
| Desenvolvimento | Maven 3.9.x recomendado, Mailpit e Docker opcional para banco e e-mail local · [guia de ambiente](docs/ambiente/EXECUCAO_LOCAL.md) |
| Homologação | Azure Container Apps, MySQL 8.4 em VM Linux e Blob Storage · [modelo e operação](infra/azure/README.md) |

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
| [Aceite da v0.1.0](https://github.com/KusKusDosKlan/streaming_de_musica/issues/21) | Criar e confirmar uma conta, entrar na web e no Android, consultar o mesmo catálogo e verificar permissões no painel. |
| [Recuperação](infra/azure/RECUPERACAO.md) | Restaurar em ambiente isolado, comparar os dados e testar o áudio sem sobrescrever a base ativa. |
| [Ensaio final](https://github.com/KusKusDosKlan/streaming_de_musica/issues/54) | Testar APK e navegador em redes diferentes, com duas contas, incluindo reprodução offline, reconexão e Jam. |

## Como contribuir

Quatro integrantes trabalham em Java e Thymeleaf e passam ao PHP após o aceite dessa etapa. Dois desenvolvem o Android em paralelo. Todos participam dos testes e da revisão.

1. Escolha uma issue e crie uma branch a partir de `develop` atualizada.
2. Faça a alteração e os testes correspondentes. Para mudar o banco, crie uma nova migração Flyway e preserve a V1.
3. Atualize os contratos, a arquitetura e o README quando a mudança afetar o uso do sistema.
4. Use Conventional Commits e abra uma PR para `develop` com a issue, os passos de teste, o resultado e as pendências. A equipe faz a revisão e o merge. A `main` recebe as entregas aprovadas.

[Plano da v0.1.0](docs/PLANO-v0.1.0.md) · [Fluxo da equipe](docs/FLUXO-DE-EQUIPE.md) · [Voltar ao sumário](#sumário)
