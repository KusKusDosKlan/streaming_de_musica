# Arquitetura do streaming de música

[Visão geral](../README.md#arquitetura-do-sistema) · [Contrato REST](api/COMUNICACAO_API_v0.1.0.md) · [Operação no Azure](GITHUB-VS-SERVIDOR.md) · [Escopo por versão](ESCOPO_DO_PROJETO.md)

A aplicação Spring Boot reúne a API REST, as páginas Thymeleaf e as regras de negócio. O painel PHP e o aplicativo Android são clientes da API. Esse desenho permite que uma alteração no catálogo passe pelas mesmas verificações de acesso, independentemente da tela que iniciou a operação.

Os fluxos descritos aqui são os previstos para o sistema integrado. O [estado atual](../README.md#estado-atual) separa o código já disponível das validações pendentes.

[Mapa do servidor](#servidor-no-azure) · [Permissões](#permissões-e-configuração-por-processo) · [Ordem de publicação](#ordem-de-publicação-e-aceite) · [Turnos e falhas](#turnos-capacidade-e-falhas) · [Backup](#backup-e-reversão)

## Componentes e responsabilidades

| Componente | Responsabilidade | Limite de acesso |
| --- | --- | --- |
| Site Thymeleaf | Montar páginas no Java e manter a sessão do navegador. | Os controllers web chamam os serviços da aplicação diretamente. |
| Android | Consultar o catálogo, tocar áudio e manter cópias privadas por conta. | Acessa a API por HTTPS e os eventos por WSS. Nenhuma credencial de infraestrutura entra no APK. |
| Painel PHP | Autenticar cada administrador, enviar alterações do catálogo e consultar relatórios. | Mantém tokens na sessão do servidor. A API confirma o papel `ADMIN` a cada operação protegida. |
| Java | Validar entradas, autorizar operações, consultar dados, entregar áudio e coordenar chat e Jam. | Define os campos de resposta e resolve cada ID de faixa para um arquivo autorizado. |
| MySQL | Persistir contas, papéis, catálogo, vínculos, histórico e dados de sincronização. | A aplicação usa uma conta de acesso a dados. As migrações usam uma identidade separada em homologação. |
| Blob Storage | Armazenar áudio e capas em contêineres privados. | O cliente solicita o recurso pelo ID. O Java controla o acesso ao arquivo. |

Na organização prevista para o [código Java](../api-java-backend/src/main/java/com/IEGP3/streamingApp/), os controllers recebem as requisições e os DTOs delimitam os campos de entrada e saída. Os serviços aplicam as regras de negócio. Os repositórios usam JPA para consultar e persistir dados. Essa divisão mantém as regras de autorização compartilhadas entre a API e as páginas.

**Limite atual.** A [configuração de segurança](../api-java-backend/src/main/java/com/IEGP3/streamingApp/config/SecurityConfig.java) libera apenas `/actuator/health` e bloqueia o restante. O [Maven](../api-java-backend/pom.xml) já inclui Spring WebSocket. Implementar as rotas, autenticar as conexões e testar os eventos de chat e Jam ainda são tarefas da equipe. As [regras de acesso](api/DECISOES_DA_EQUIPE.md) especificam JWT de 10 minutos e renovação de uso único com validade de 24 horas.

## Do cadastro do álbum à consulta no celular

Exemplo previsto para o painel completo, com um artista já cadastrado e um ouvinte autenticado no Android. Na fundação, o painel começa pela leitura administrativa de artistas. A criação de álbuns pela interface vem depois.

```mermaid
sequenceDiagram
    participant P as Painel PHP
    participant J as Spring Boot
    participant B as MySQL
    participant A as Android
    P->>J: POST /api/v1/admin/albums
    J->>J: Validar administrador e dados
    alt Sem permissão
        J-->>P: 403 · acesso negado
    else Operação autorizada e dados válidos
        J->>B: Gravar álbum e vínculo com artista
        B-->>J: Identificador do álbum
        J-->>P: 201 · álbum criado
        A->>J: GET /api/v1/albums/{id}
        J->>J: Conferir acesso ao catálogo
        J->>B: Consultar álbum
        B-->>J: Metadados
        J-->>A: 200 · detalhes do álbum
    end
```

O site consulta o mesmo serviço de catálogo para renderizar a página. A criação de um álbum não publica automaticamente uma faixa. O envio e a publicação do áudio fazem parte das [tarefas da v0.3.0](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/3).

## Reprodução, Jam e uso offline

| Fluxo | Comportamento esperado | Como verificar |
| --- | --- | --- |
| [Áudio por HTTPS](https://github.com/KusKusDosKlan/streaming_de_musica/issues/30) | A API autoriza o acesso e resolve o arquivo privado. O player usa `Range` para avançar sem baixar tudo de novo. | Comparar os bytes do arquivo e dos trechos. Esperar `200` para leitura integral, `206` com `Content-Range` para intervalo válido e `416` para intervalo impossível. |
| [Chat](https://github.com/KusKusDosKlan/streaming_de_musica/issues/43) | Web e Android trocam mensagens e referências de faixas e playlists. O servidor valida a participação na conversa. | Reconectar, conferir o histórico sem duplicações e negar leitura a outra conta. |
| [Jam](https://github.com/KusKusDosKlan/streaming_de_musica/issues/45) | O anfitrião controla a fila. O servidor distribui faixa, posição, pausa e retomada via WSS. Cada player busca seu áudio por HTTPS. | Medir o desvio entre os dois players após pausa e reconexão. Conferir o encerramento quando o anfitrião sair. |
| [Offline](https://github.com/KusKusDosKlan/streaming_de_musica/issues/40) | O Android guarda downloads completos em área privada. A reprodução local não exige renovação periódica de licença. | Baixar, ativar modo avião, reiniciar o app, reproduzir e remover a cópia. |
| [Sincronização](https://github.com/KusKusDosKlan/streaming_de_musica/issues/39) | O Android mantém uma fila por conta, com ID único por evento. Ao voltar à rede, envia as reproduções com autenticação válida e atualiza os metadados. | Interromper uma confirmação e reenviar. Cada reprodução deve aparecer uma única vez no histórico. |

A validade dos tokens se aplica às chamadas autenticadas. Para adotar o modelo offline, a [tarefa de migração](https://github.com/KusKusDosKlan/streaming_de_musica/issues/37) prevê retirar a obrigatoriedade de `downloads.license_valid_until` em uma nova versão do banco. Preserve o [script V1](../api-java-backend/src/main/resources/db/migration/V1__create_tables.sql).

A [simulação de pagamento](https://github.com/KusKusDosKlan/streaming_de_musica/issues/44) é local e usa dados fictícios. Aprovação, recusa e cancelamento não alteram os papéis de acesso nem geram cobranças.

## Desenvolvimento e homologação

| Recurso | Desenvolvimento local | Homologação no Azure |
| --- | --- | --- |
| Aplicação web e API | Spring Boot na porta `8080` | Azure Container Apps com entrada pública HTTPS e suporte previsto a WSS |
| Painel | PHP em `127.0.0.1:8000` | Container App separado, com entrada interna e acesso administrativo a validar |
| Banco | MySQL no Windows ou em Docker | MySQL 8.4 em uma VM Linux privada |
| Áudio e capas | Diretório de teste e arquivos autorizados | Blob Storage privado com histórico de versões |
| E-mail | Mailpit com SMTP na porta `1025` | Serviço SMTP de teste configurado na aplicação |
| Configuração | Variáveis de processo e chaves temporárias | Identidades gerenciadas e referências protegidas a segredos |

O [guia do Azure](../infra/azure/README.md) descreve a configuração dos serviços. Consulte também os [turnos do banco](../infra/azure/TURNOS.md) antes dos testes de integração.

## Servidor no Azure

**O que acontece quando alguém abre o site?** A entrada pública do Azure Container Apps recebe a conexão HTTPS. No desenho final, ela encaminha o pedido ao Spring Boot. O Java monta a página, consulta o catálogo no MySQL e devolve o HTML. O Android usa o mesmo servidor, mas pede dados em JSON. Para ouvir uma faixa, cada player pede ao Java os bytes que precisa. O banco guarda a referência do arquivo, enquanto os bytes ficam no Blob Storage.

**O que a equipe já conseguiu abrir?** Na [conferência de 19/12](https://github.com/KusKusDosKlan/streaming_de_musica/issues/47), o navegador recebeu a página padrão da Microsoft. O endereço HTTPS funcionou. Ainda falta demonstrar uma requisição que passe pelo Java publicado, consulte o banco privado e devolva dados do projeto.

### Mapa de rede e serviços

O diagrama mostra o destino da homologação em **Brazil South**. As setas indicam quem inicia a comunicação. Os dois aplicativos compartilham uma sub-rede da rede virtual (VNet) com acesso à VM. Os serviços gerenciados aparecem fora desse bloco porque não há evidência de pontos de extremidade privados para todos eles.

```mermaid
flowchart TD
    WEB["Navegador e Android"] -->|HTTPS e WSS 443| IN["Entrada pública do Java"]
    ADM["Administrador"] -.->|Acesso a validar| GATE["Acesso administrativo proposto"]
    subgraph ACA["Ambiente do Azure Container Apps"]
        IN -->|8080 previsto| JAVA["Spring Boot · API e Thymeleaf"]
        GATE -.->|HTTPS interno| PHP["Painel PHP"]
        PHP -->|HTTPS · API REST| JAVA
    end
    subgraph VM["VM Linux privada"]
        DB[("MySQL 8.4 em Podman")] --- DISK["Disco persistente"]
    end
    JAVA -->|JDBC e TLS · 3306| DB
    JAVA -->|HTTPS| MEDIA["Blob privado · áudio e capas"]
    JAVA -->|SMTP com TLS| MAIL["E-mail de teste"]
    JAVA -->|Identidade da API| KV["Key Vault"]
    PHP -->|Identidade do painel| KV
    OPS["Logic Apps · turnos"] -->|Iniciar e desalocar| VM
```

**Acesso ao painel.** Com ingresso interno, apenas aplicações do mesmo ambiente conseguem alcançar diretamente o painel. Estar no Wi-Fi da escola ou conhecer a URL não basta. Uma opção para a equipe avaliar é um proxy autenticado no mesmo ambiente, restrito aos administradores, que encaminhe somente o tráfego do painel. A decisão de acesso, o custo e a configuração ainda estão em aberto. O teste precisa mostrar um administrador entrando pelo caminho aprovado, um usuário comum impedido e o endereço interno inacessível diretamente pela internet. O Java continua responsável por exigir `ADMIN`.

### O que existe e o que falta ligar

| Onde conferir | Evidência disponível | Próximo teste |
| --- | --- | --- |
| [Aplicações e rede](https://github.com/KusKusDosKlan/streaming_de_musica/issues/47) | Entrada HTTPS pública de demonstração e painel interno. No [Bicep](../infra/azure/servicos.bicep), ambos usam a imagem de exemplo na porta 80, com 0 a 1 réplica. | Publicar imagens revisadas. Confirmar a porta de cada processo e verificar a versão pelo digest da imagem e por uma consulta funcional. |
| [Máquina virtual](../infra/azure/TURNOS.md) | Ubuntu 24.04 LTS, Standard_D2as_v4, 2 vCPUs, 8 GiB de memória e disco P6 de 64 GiB. MySQL 8.4 em Podman sem privilégios de administrador. Testes na VM confirmaram consulta, TLS e retomada do banco. | Comprovar a conexão a partir do Java e a recuperação do conjunto de conexões após o turno. |
| [Mídias](https://github.com/KusKusDosKlan/streaming_de_musica/issues/48) | Armazenamento com versões e recuperação de itens excluídos por sete dias. Acesso anônimo e chave compartilhada desabilitados. | Testar a identidade do Java em `audio` e `capas`, negar acesso anônimo e reproduzir pelo player. |
| [Imagens, segredos e logs](../infra/azure/servicos.bicep) | O modelo define registro ACR Basic, Key Vault, identidade por aplicativo e logs de sistema no Log Analytics. | Conferir permissões efetivas, leitura da imagem e de cada segredo, além da chegada dos logs da aplicação sem dados sensíveis. |
| [E-mail](ambiente/EXECUCAO_LOCAL.md) | O Mailpit local recebe SMTP em 1025. A CI usa o serviço em ambiente isolado. | Escolher o SMTP de teste de homologação, validar TLS e abrir um link de confirmação que volte ao site HTTPS correto. |

A opção de MySQL gerenciado não estava disponível para a assinatura na região escolhida. A VM mantém banco e aplicativos na mesma região e permite operar sem o computador do laboratório. Em troca, a equipe precisa cuidar de atualizações, capacidade do disco, reinício e cópias independentes. **Há uma única VM de banco**. Se ela parar, as funções que consultam o MySQL ficam indisponíveis. O laboratório Windows continua sendo uma alternativa de desenvolvimento local.

O [modelo de serviços](../infra/azure/servicos.bicep) usa a rede existente. A VM, o MySQL e os fluxos de turno foram preparados separadamente. Para conferir o ambiente atual, sigam a [verificação sem reinstalação](../infra/azure/README.md). O comando `hml.sh testar` confere a demonstração e o ingresso do painel. Ele não autentica uma conta nem executa consultas Java.

### Permissões e configuração por processo

| Processo | Configuração de homologação a preparar | Como saber se está correta |
| --- | --- | --- |
| Java e Thymeleaf | Imagem com Java 17 e o JAR validado. `SPRING_PROFILES_ACTIVE=prod`, `SERVER_ADDRESS=0.0.0.0` e `SERVER_PORT=8080` dentro do contêiner. Definir `targetPort` como 8080 e `APP_PUBLIC_BASE_URL` com a origem HTTPS. | O [perfil prod](../api-java-backend/src/main/resources/application-prod.yml) escuta apenas na interface local por padrão. Conferir o encaminhamento externo em 443, a resposta do Java e os links gerados. Manter 8080 interno. |
| Java e MySQL | `DB_URL` com DNS privado, `sslMode=VERIFY_IDENTITY` e autoridade certificadora confiável no Java. `DB_USERNAME` e `DB_PASSWORD` da conta de execução. | Ler e gravar um registro fictício via API. Confirmar a recusa de certificado não confiável em teste isolado. A conta da aplicação não deve alterar tabelas. |
| Migrações | Rotina separada na rede privada, com a credencial de migração e os scripts do mesmo commit. Preservar a V1. | Conferir `validate`, `migrate` e `flyway_schema_history` antes de iniciar a aplicação com `SPRING_FLYWAY_ENABLED=false`. Manter a validação do Hibernate. Essa rotina ainda precisa ser preparada. |
| Java e serviços externos | `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` e `JWT_SECRET` por ambiente. Usar referências ao cofre para valores secretos. | O perfil ativa STARTTLS. Confirmar que o cliente exige criptografia e verifica o servidor. `STORAGE_AUDIO_DIR` aponta para um diretório. Essa variável sozinha não conecta o [serviço de armazenamento](../api-java-backend/src/main/java/com/IEGP3/streamingApp/util/StorageService.java) ao Blob. |
| PHP | Imagem com PHP 8.2 ou superior, dependências do Composer e raiz web em `public/`. `STREAMING_API_BASE_URL` aponta para a API HTTPS com `/api/v1/`. | O [cliente atual](../admin-panel-php/app/models/ApiClient.php) ainda exige token global. Na [#18](https://github.com/KusKusDosKlan/streaming_de_musica/issues/18), substituí-lo pelo login individual, sessão no servidor, renovação, logout e CSRF. Testar `GET /api/v1/admin/artists`, inclusive 401 e 403. |
| Android | Configurar o endereço HTTPS com `/api/v1` no build de homologação. O [cliente inicial](../mobile-app-reactnative/src/api/apiClient.ts) ainda aponta para o emulador. | Instalar o APK em aparelho real, desligar o Wi-Fi e consultar o catálogo. O APK não recebe chaves de armazenamento nem credenciais do banco. |

**Duas verificações de acesso são necessárias.** A regra de rede da VM permite TCP 3306 a partir da sub-rede compartilhada pelos aplicativos. Ela não identifica o processo Java. Por isso, somente a API recebe a conta SQL de execução. O painel não recebe acesso ao segredo SQL, à conta de migração nem aos arquivos privados. Conferir o alcance de cada identidade no cofre e no Blob, sem copiar os valores para logs ou capturas.

O [YAML comum](../api-java-backend/src/main/resources/application.yml) liga o Flyway na inicialização. Enquanto a rotina separada não estiver pronta, ensaiem as migrações localmente e resolvam a separação de contas antes de publicar. Evitem conceder poderes administrativos ao Java para contornar uma falha de inicialização.

### Ordem de publicação e aceite

A meta da [v0.1.0](PLANO-v0.1.0.md) é o aceite local até **08/01/2027**. Java e Thymeleaf vêm antes do painel PHP. Android avança com dados simulados até a integração. A equipe pode preparar rede, empacotamento e recuperação em paralelo. A [v0.6.0](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/6) exige as funcionalidades anteriores juntas no Azure até **20/01/2027**. Não deixem o primeiro teste de conexão para o dia 20.

| Ordem e responsáveis sugeridos | O que fazer | Evidência para avançar |
| --- | --- | --- |
| 1. Seis integrantes e titular · [#46](https://github.com/KusKusDosKlan/streaming_de_musica/issues/46) | Conferir assinatura, saldo, cotas, alertas, janela, responsável e suplente. Escolher o acesso ao painel. | Plano revisado e autorização humana. Registrar apenas a decisão e os limites, sem identificadores privados. |
| 2. Java e dados · [#7](https://github.com/KusKusDosKlan/streaming_de_musica/issues/7) e [#8](https://github.com/KusKusDosKlan/streaming_de_musica/issues/8) | Repetir o [guia local](ambiente/EXECUCAO_LOCAL.md) em duas máquinas. Testar banco vazio e atualização a partir da V1 em bases descartáveis. | Build, Flyway, health, Mailpit e página PHP inicial por máquina. A CI complementa essas evidências. |
| 3. Java e PHP · [#47](https://github.com/KusKusDosKlan/streaming_de_musica/issues/47) | Depois do aceite local pertinente, preparar uma imagem por aplicação. Registrar o SHA do código, o digest de cada imagem no ACR, a revisão anterior e a versão do banco. | Confirmar que cada Container App consegue ler a imagem aprovada. Os exemplos de empacotamento do [guia](GITHUB-VS-SERVIDOR.md) ainda precisam virar builds reproduzíveis. |
| 4. Operação autorizada · [#47](https://github.com/KusKusDosKlan/streaming_de_musica/issues/47) | Conferir a cópia de segurança, o banco e as migrações. Publicar o Java primeiro. Depois ligar o painel e apontar o APK para a API. | `GET /actuator/health` com 200 e `UP`, login e renovação, consulta real, recusa de usuário comum no painel, e-mail de teste e leitura parcial de uma faixa. |
| 5. Dados e clientes · [#48](https://github.com/KusKusDosKlan/streaming_de_musica/issues/48) | Restaurar a cópia externa em destino isolado e ensaiar a volta à versão anterior. | Relacionar banco e mídias, reproduzir pelo app e registrar separadamente os tempos de recuperação e de reversão. |
| 6. Android e web · [#49](https://github.com/KusKusDosKlan/streaming_de_musica/issues/49) | Testar o APK em dados móveis, navegador em outra rede e painel pelo acesso autorizado. Usar duas contas fictícias. | Cadastro, catálogo, áudio, offline e volta à rede, chat e Jam por WSS, simulação sem cobrança e resposta a falha controlada. |

A publicação e qualquer gasto dependem de autorização e execução humanas. O GitHub Actions oferece [verificações de PR](CI.md). Integrar um commit não altera a imagem em execução no Azure.

### Como verificar o caminho de uma faixa

1. **Catálogo.** Com uma conta de teste, abrir um álbum no site e no Android. Comparar o ID e o título da mesma faixa. O catálogo deve funcionar mesmo sem transferir o arquivo de áudio.
2. **Reprodução.** Usar uma faixa autorizada maior que 1 KiB. Pedir `Range: bytes=0-1023` e verificar `206`, 1.024 bytes e `Content-Range` com início 0 e fim 1023. Comparar com os primeiros bytes da amostra. Testar também uma conta sem permissão e conferir que nenhum byte de áudio foi entregue.
3. **Jam.** Com duas contas, pausar no navegador do anfitrião, reconectar o Android e retomar pelo anfitrião. Conferir se o comando do anfitrião chegou por WSS e se o segundo player pediu o trecho por HTTPS. Uma resposta de áudio bem-sucedida não prova que a fila foi sincronizada.

### Turnos, capacidade e falhas

Os [turnos](../infra/azure/TURNOS.md) controlam somente a VM do banco, mediante pedido para aquele dia em Brasília. A tarde começa a partir das **12h40** e termina às **18h**. A aula vai das **18h40 às 21h45**. O histórico de 18/12 mostra os dois ciclos completos e uma partida extra encerrada manualmente. Falta rodar o conferidor contra a assinatura e medir a retomada pelo Java. O estado atual precisa ser conferido no portal.

1. **Antes do turno**, conferir orçamento e autorização. Após a partida, medir separadamente quando a VM entra em execução, quando o MySQL responde e quando a API devolve o catálogo. Prever uma janela autorizada que cubra toda a apresentação.
2. **Durante o uso**, distinguir a sonda de inicialização da sonda de vida do processo e da prontidão para receber tráfego. Uma falha do SMTP pode afetar a saúde agregada. Investigar a dependência antes de reiniciar o Java.
3. **No ensaio de capacidade**, chegar gradualmente a 50 usuários simultâneos com autorização e dados fictícios. Comparar a primeira requisição com o sistema aquecido. Medir erros, tempo de resposta de 95% dos pedidos (p95), conexões SQL, CPU, memória, tráfego e quedas de WSS. A capacidade ainda não foi demonstrada.
4. **Antes de encerrar**, preservar os dados e conferir a cópia do dia. Depois, confirmar a VM em **Parada (desalocada)**. Conferir no [controle de custos](../infra/azure/CUSTOS.md) também disco, registro, logs, cópias e tráfego. Considerar apenas o crédito da assinatura usada, sem somar saldos dos colegas.

O modelo permite reduzir cada aplicação a zero réplicas. Uma nova partida pode atrasar a primeira resposta. Reiniciar a única réplica também pode perder sessões em memória. Antes de ampliar o número de réplicas, validar como a sessão PHP, a sessão web e o estado compartilhado da Jam sobreviverão à troca de instância.

| Sintoma no ensaio | Primeira conferência | Resultado para liberar |
| --- | --- | --- |
| A URL responde 200 e exibe a página padrão | Comparar digest, revisão e porta de destino com o processo real. | Health do Spring e catálogo do projeto com conta de teste. |
| O banco voltou e o login ainda falha | Separar resolução DNS, certificado, credencial, migração e renovação das conexões Java. | Nova leitura bem-sucedida e nenhuma gravação duplicada após reconexão. |
| O áudio começa e falha ao avançar | Conferir referência da faixa, acesso ao Blob e intervalo solicitado. | Trecho correto com 206 e `Content-Range`, intervalo impossível com 416. |
| O player funciona, mas a Jam perde o estado | Conferir conexão WSS, autorização da sala e retomada dos eventos. | Os dois clientes retomam fila, faixa e posição sem duplicar comandos. |

Correlacionar os eventos por horário, revisão e identificador da requisição. O modelo encaminha `ContainerAppSystemLogs`. Conferir à parte se os registros da aplicação chegam ao destino. Não registrar tokens, cookies, senhas, links de recuperação ou corpos de login.

### Backup e reversão

O [ensaio de 19/12](https://github.com/KusKusDosKlan/streaming_de_musica/issues/48) restaurou dados fictícios entre duas instâncias descartáveis de MySQL 8.4 e conferiu um áudio sintético. Os **9,24 segundos** mediram aquele ensaio isolado. A [PR #76](https://github.com/KusKusDosKlan/streaming_de_musica/pull/76) acrescentou uma checagem de áudio antes de criar a pasta de destino. Ainda não há comprovação da recuperação completa por um ouvinte.

- **Antes da publicação**, combinar plantão, retenção e frequência. A [proposta de recuperação](../infra/azure/RECUPERACAO.md) prevê cópia coordenada antes das mudanças e ao fim dos dias com gravações. Manter fora da VM o banco protegido e um conjunto recuperável das mídias com ID, versão e resumo de integridade. Os sete dias de recuperação de exclusões do Blob não cobrem o MySQL.
- **Se a imagem falhar**, confirmar que a revisão anterior entende o esquema atual. Voltar à imagem compatível pelo digest aprovado, conferir a configuração e repetir login, catálogo e reprodução. Trocar a imagem mantém as tabelas existentes.
- **Se os dados falharem**, interromper escritas e preservar a origem. Restaurar em destino isolado, comparar contagens e referências, entrar com uma conta fictícia e tocar uma faixa do início e do meio. Cronometrar até o primeiro uso bem-sucedido. Somente o responsável autorizado decide a troca de destino.

### O que falta comprovar no Azure

Usar as [Issues #46 a #49](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/6) para registrar uma linha por teste, com data e hora de Brasília, ambiente, PR, SHA, digest ou versão do APK, rede, resultado esperado e observado, duração, impedimento e revisão humana. Registrar separadamente simulação, teste local, CI e teste no Azure.

A [regressão](https://github.com/KusKusDosKlan/streaming_de_musica/issues/50) começa em **21/01**. Identificar a [candidata](https://github.com/KusKusDosKlan/streaming_de_musica/issues/51) até **30/01** e [ensaiar](https://github.com/KusKusDosKlan/streaming_de_musica/issues/54) até **02/02**. Na [apresentação de 03/02](https://github.com/KusKusDosKlan/streaming_de_musica/issues/53), conferir o SHA demonstrado, HTTPS, banco, login, streaming, chat, Jam e uma conexão externa. A cópia local é contingência. O Azure precisa estar operacional.

**Referências técnicas** · [Entrada HTTPS e WebSocket](https://learn.microsoft.com/en-us/azure/container-apps/ingress-overview) · [Comunicação interna](https://learn.microsoft.com/en-us/azure/container-apps/connect-apps) · [Identidades e segredos](https://learn.microsoft.com/en-us/azure/container-apps/manage-secrets) · [Sondas](https://learn.microsoft.com/en-us/azure/container-apps/health-probes) · [TLS no Connector/J](https://dev.mysql.com/doc/connector-j/en/connector-j-reference-using-ssl.html)
