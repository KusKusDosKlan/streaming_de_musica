# Streaming de música · Plano da v0.1.0

**O que precisa funcionar?** Uma segunda pessoa consegue instalar o projeto, criar uma conta fictícia, receber o e-mail de teste, entrar pela web e pelo Android e consultar o mesmo catálogo. O painel consulta a API como administrador. A entrega termina com as evidências da [Issue #21](https://github.com/KusKusDosKlan/streaming_de_musica/issues/21). A equipe já prepara o servidor em paralelo. A publicação dos aplicativos acontece depois dos testes locais.

O [escopo](ESCOPO_DO_PROJETO.md) mantém áudio, player, upload, playlists, offline, chat, Jam e pagamentos fora desta versão. A API é a parte do Java que recebe os pedidos do celular e do painel. Cada operação tem um endereço e uma ação, que juntos formam um **endpoint**. Os [21 pedidos previstos](api/COMUNICACAO_API_v0.1.0.md) ainda precisam de implementação e testes. No início, só está liberado o endereço de verificação do serviço, `/actuator/health`.

## 1. Seis pessoas, duas frentes de execução

J1 a J4 e M1 a M2 identificam funções sugeridas. A equipe escolhe os nomes e mantém um responsável por tarefa (Issue). As quatro pessoas da primeira frente passam juntas para o painel **depois do aceite de todo o Java da v0.1.0**, incluindo a web. Até lá, o PHP só participa da conferência do ambiente e dos contratos.

## Como ler as tarefas

- A **sessão** mantém o usuário identificado. O **JWT** é um comprovante de acesso assinado. O **refresh** é um código separado que serve para renovar o acesso.
- **HTTP** define como os programas trocam pedidos e respostas. **REST** é a forma escolhida de organizar esses pedidos. **JSON** é o formato dos dados. **Guzzle** é a ferramenta que o PHP usa para fazer pedidos ao Java.
- O **Flyway** aplica mudanças nas tabelas em ordem. Chamamos cada mudança de **migração**. O **DTO** reúne os campos que podem ser enviados ou recebidos. Uma **fixture** é um conjunto de dados de teste.
- **MVC** separa os dados, a tela e o código que recebe os pedidos. **CSRF** é uma tentativa de fazer o navegador executar uma ação sem a autorização da pessoa. A tela precisa se proteger contra isso.
- **Build** é a preparação de uma versão executável. **CI** é a verificação automática das mudanças. As mensagens de teste passam por um serviço de envio de e-mail chamado **SMTP**.

### Tarefas de cada pessoa

| Pessoa | Primeiro ciclo | Segundo ciclo |
| --- | --- | --- |
| J1 | Modelo de conta com J3, cadastro, e-mail e recuperação (#9, #10, #13) | Login, renovação, sessão, logout e CSRF do painel |
| J2 | Validar o acesso, trocar códigos usados, encerrar sessões e separar a segurança do site e da API (#11, #12, #14) | Cliente Guzzle por sessão e tratamento de erros HTTP |
| J3 | Criar tabelas e testar a gravação dos dados (#8, #9), catálogo (#15) | Consulta administrativa, dados fictícios e integração com a API |
| J4 | Administração de artistas e álbuns com J3 (#16), Thymeleaf (#19) | Montar as telas, exibir texto sem executar código e testar no navegador |
| M1 | Android nativo, navegação e estados de tela com dados simulados (#17) | Build, instalação, teste de rede e acessibilidade no aparelho |
| M2 | Cliente HTTP, formatos JSON, armazenamento seguro e testes com respostas simuladas (#17) | API real, renovação, logout, paginação e cenários negativos |

**Participação dos seis.** Em cada rodada, cada dupla entrega uma evidência na outra frente e revisa trabalho de outra pessoa. J1 e J2 exercitam login e saída no Android com M1. J3 e J4 conferem paginação no app com M2. M1 reproduz a sessão web e depois testa o painel. M2 testa a autorização REST e depois simula falhas da API para o PHP. Registrem o resultado na Issue. Fazer revisão cruzada não exige acesso de administrador do Azure.

| Rodízio proposto | Titular e apoio | Entrega |
| --- | --- | --- |
| Ambiente (#7) | J3 e M1 | Reprodução em dois computadores e captura de e-mail |
| Verificações contínuas (#20) | J2 e M2 | Comandos por módulo e evidência de falha controlada seguida de correção |
| Homologação e recuperação | J4 e J1 | Estimativa, rede, implantação e teste de restauração sob supervisão de quem controla a assinatura |

## 2. Ordem de execução

Os números são os da [lista de Issues](https://github.com/KusKusDosKlan/streaming_de_musica/issues). A #6 consolidou a documentação. Confiram as [decisões da API](api/DECISOES_DA_EQUIPE.md) antes de mudar um formato.

| Ordem | Dependência e tarefa | Evidência para avançar |
| --- | --- | --- |
| 1 | [Ambiente #7](ambiente/EXECUCAO_LOCAL.md) e revisão dos contratos de #6 | Outra máquina executa API com banco, SMTP de teste e página inicial PHP. A dupla mobile prepara #17 com respostas simuladas. |
| 2 | #8 → #9 após revisar #6 | Aplicar migrations em base vazia e em cópia de teste da V1. Verificar e-mail único, papéis, tokens, relacionamentos, DTOs sem campos internos e fixture de catálogo. |
| 3 | #10 após #7 e #9 → #11 → #12 | O cadastro cria um usuário comum (USER) e protege a senha com BCrypt, que permite verificá-la sem guardar o texto original. Confirmar e-mail, bloquear token usado, entrar, renovar e sair. Testar duas renovações concorrentes com o mesmo token. Só uma deve funcionar. |
| 4 | #13 e #14 em paralelo após #12 | Recuperação invalida sessões web e refresh anteriores. A API distingue acesso ausente ou inválido (401) de falta de permissão (403). Web usa sessão e CSRF. Conferir expiração e respostas sem dados sensíveis. |
| 5 | #15 e #16 após #9 e #14. Depois #19 depende de #15 e #14 | Listar e detalhar faixas, artistas e álbuns. O administrador (ADMIN) cadastra, consulta, altera e exclui artistas e álbuns. Conferir dependências, 404, página vazia, login web, acesso privado e logout. |
| 6 | Aceite Java. Finalizar #17 com #11, #12 e #15 disponíveis | Quatro integrantes demonstram os fluxos Java e web abaixo. A dupla mobile já pode integrar assim que os endpoints necessários estiverem disponíveis. |
| 7 | Os mesmos quatro implementam #18 após o aceite Java | Uma sessão ADMIN consulta artistas no painel. Testar USER, expiração, demora excessiva na resposta, JSON inválido, CSRF e logout. |
| 8 | #20 começa após #7 e evolui em paralelo. #21 reúne todas as entregas | Repetir os fluxos em outra máquina, registrar evidências e limitações, revisar e aprovar a integração. Só após essa conferência a equipe decide quando integrar a versão e marcá-la com o nome `v0.1.0`. |
| 9 | [Homologação Azure](GITHUB-VS-SERVIDOR.md) | Usar o commit aprovado, testar em outra rede, validar custo, logs e recuperação. |

### O que libera a passagem do Java para o PHP

- [ ] #8 e #9 passaram com MySQL de teste, inclusive atualização da V1. A conta ADMIN de demonstração tem criação controlada e nenhuma senha fixa foi versionada.
- [ ] #10 a #14 passaram com e-mail capturado. Acesso JWT dura 10 minutos. O código de renovação aleatório dura 24 horas e é substituído em uma única operação, sem permitir dois usos. A saída revoga o refresh. Um JWT já emitido pode durar até sua expiração original. Confirmação vale 24 horas e recuperação vale 30 minutos, ambas de uso único.
- [ ] #15, #16 e #19 passaram para usuário anônimo, USER e ADMIN conforme o contrato. Web e API usam os mesmos serviços. O catálogo usa metadados fictícios, sem depender de áudio.
- [ ] Build e testes Java passaram. A dupla mobile conferiu os exemplos de login, renovação e catálogo. Os erros observados e os links das PRs estão nas Issues. Testes do painel completo entram após a transição.

## 3. Como o código se conecta

O programa que roda no servidor, chamado **backend**, usa Spring Boot. Um pedido passa por três partes. O controller recebe o pedido, o serviço aplica as regras e o repository consulta o banco. A ferramenta JPA ajuda a transformar registros do banco em objetos Java. Os pacotes ficam em `api-java-backend/src/main/java/com/IEGP3/streamingApp/`. Uma regra compartilhada, como impedir a remoção de um artista com álbuns dependentes, fica no serviço Java.

```mermaid
flowchart TD
    APP[Android] --> REST[Controller REST]
    ADMIN[Painel PHP] --> REST
    WEB[Navegador] --> MVC[Controller web]
    REST --> SERV[Serviço Java]
    MVC --> SERV
    SERV --> REPO[Repository JPA]
    REPO --> DB[(MySQL)]
    SERV --> MAIL[SMTP de teste]
    MVC --> VIEWS[Thymeleaf]
```

| Onde | Trabalho e limite |
| --- | --- |
| `config/` e `security/` | Separar segurança para a API e o site. Validar identidade e papéis antes da operação, com autorização também para operações administrativas. |
| `controller/rest/`, `controller/admin/` e `dto/` | Validar os pedidos, chamar o serviço e devolver status e DTOs. Omitir hash, tokens internos e caminhos de arquivos. |
| `controller/web/` e `src/main/resources/templates/` | Montar o modelo para o Thymeleaf com os mesmos serviços. O site mantém uma sessão no navegador. A API recebe o código de acesso a cada pedido, no formato Bearer. |
| `service/` | Aplicar regras e transações, consumir tokens, iniciar envio de e-mail e organizar consultas. |
| `model/`, `repository/` e `src/main/resources/db/migration/` | Mapear e consultar entidades. Acrescentar nova migration para refresh e guardar hashes. Preservar a V1 compartilhada. |
| `admin-panel-php/` | Somente `public/` vai para o servidor web. Substituir o token global do cliente atual por login individual. A sessão PHP guarda os tokens no servidor e o navegador recebe cookie de sessão. |
| `mobile-app-reactnative/src/api/` | Fazer a URL depender do ambiente, guardar o access token em memória e o refresh no armazenamento seguro do Android. Limpar ambos na saída. |

**Como o celular busca as primeiras 20 faixas?** Depois do login, o Android pede `GET /api/v1/tracks?page=0&size=20&sort=id,asc`. O filtro valida o JWT. O controller valida os parâmetros. O serviço consulta o repository e monta o DTO. O app lê `items`, `page`, `size`, `totalElements` e `totalPages`. A implementação inicial de `trackApi.ts` espera uma lista e envia `search`. Corrigir em #17 e testar vazio e falha de rede. Na web, o controller chama o mesmo serviço e renderiza os itens como HTML.

**Como o painel consulta artistas?** No painel, um ADMIN entra pela API. O PHP usa a sessão para chamar `GET /api/v1/admin/artists`. Sem credencial válida, tratar 401. Com papel insuficiente, tratar 403. Se o Java não responder, exibir erro controlado. O painel nunca recebe a senha do banco. As telas completas de cadastro, consulta, alteração, exclusão e envio de arquivos ficam para depois.

## 4. Como entregar uma mudança

Seguir o [fluxo diário de branches, commits e revisão](FLUXO-DE-EQUIPE.md). Para cada teste anexar apenas ambiente, SHA, comando, resultado e evidência sem segredos. Uma PR parcial pode avançar sem encerrar a Issue. Um registro de revisão exige a ação real de quem revisou.
