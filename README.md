# Streaming de música

A ideia é que uma pessoa encontre o mesmo álbum pelo celular e pelo site. Um administrador cadastra o álbum pelo painel. O programa em Java confere se ele tem permissão e salva os dados no banco. Assim, o celular e o site consultam um único catálogo.

**O que já dá para conferir?** O projeto tem uma estrutura inicial, guias de instalação e um banco privado para testes no Azure. A página de demonstração do Azure ainda não consulta esse banco. A primeira versão, v0.1.0, só estará pronta depois que a equipe testar as contas e o catálogo nos três canais.

## Por onde começar

| Quero… | Abra este guia |
| --- | --- |
| Saber o que entra em cada versão | [Entregas e prazos](docs/ESCOPO_DO_PROJETO.md) |
| Dividir o trabalho entre as seis pessoas | [Plano da primeira versão](docs/PLANO-v0.1.0.md) |
| Rodar o projeto no computador | [Instalação e primeiro teste](docs/ambiente/EXECUCAO_LOCAL.md) |
| Entender como o celular pede uma música ao Java | [Comunicação entre as partes](docs/api/api-contratos.md) |
| Usar o banco da escola na nuvem | [Servidor](docs/GITHUB-VS-SERVIDOR.md) · [Horários](infra/azure/TURNOS.md) · [Custos](infra/azure/CUSTOS.md) |
| Enviar uma alteração e pedir revisão | [Passo a passo no GitHub](docs/FLUXO-DE-EQUIPE.md) |

## Como as peças trabalham juntas

A **API** é o conjunto de pedidos que um programa aceita de outro. Por exemplo, o celular pede a lista de faixas ao Java. O Java verifica o acesso, consulta o banco e devolve os títulos e artistas. A equipe chama esses dados que descrevem a música de **metadados**. O som fica em um arquivo separado.

| Parte | O que faz | Onde procurar |
| --- | --- | --- |
| Java | Confere contas e permissões, aplica as regras e consulta o banco | `api-java-backend/` |
| Site | O Java monta as páginas do navegador com a ferramenta Thymeleaf | `api-java-backend/src/main/resources/templates/` |
| Painel em PHP | O administrador pede alterações à API. O painel nunca recebe a senha do banco | `admin-panel-php/` |
| Aplicativo Android | Mostra as respostas da API. A equipe escreve as telas em React Native com TypeScript | `mobile-app-reactnative/` |
| MySQL | Guarda contas, artistas, álbuns e relações entre eles | [Instalação para testes locais](infra/windows/README.md) |
| Azure | Hospeda o ambiente de teste da equipe. O plano prevê arquivos de áudio e capas em armazenamento privado | `infra/azure/` |

No Java, quem recebe o pedido é o **controller**. O **service** decide o que é permitido. O **repository** lê ou grava dados. O **DTO** define os campos que podem entrar ou sair. Por exemplo, uma resposta com o nome de uma conta deve omitir a senha e qualquer dado usado para validá-la.

## Primeira versão

Quatro integrantes terminam o Java e o site, com testes, antes de começar o painel PHP. Os outros dois preparam o Android em paralelo, usando respostas de exemplo até que a API esteja disponível. Todos revisam, testam e participam da preparação do servidor.

Na primeira demonstração local, o usuário deverá conseguir criar a conta, confirmar o e-mail, entrar, recuperar a senha, consultar o catálogo por páginas e sair. O administrador deverá conseguir fazer as primeiras operações de cadastro. A reprodução de música começa na etapa seguinte. A [tarefa de conferência final da fundação](https://github.com/KusKusDosKlan/streaming_de_musica/issues/21) reúne as provas de que tudo funcionou.

## Primeiro teste no computador

Siga o [guia de instalação](docs/ambiente/EXECUCAO_LOCAL.md) antes dos comandos. Ele explica como preparar Java 17, Maven, MySQL e a caixa de e-mail de teste. O projeto usa Spring Boot 3.5.16 para iniciar o Java. Confira as versões nos arquivos de cada parte do projeto.

1. Com o banco e a caixa de e-mail disponíveis, abra um terminal na pasta `api-java-backend`. Rode um comando por vez. Pare se o primeiro falhar.

```sh
mvn clean verify
mvn spring-boot:run
```

2. Abra [a verificação do Java](http://localhost:8080/actuator/health). Procure `UP`. Isso indica que as verificações configuradas passaram. A configuração inicial bloqueia as demais páginas. Ainda é preciso testar o cadastro, o acesso e o catálogo.
3. Em outro terminal, na pasta `admin-panel-php`, instale as bibliotecas com o Composer e inicie o servidor de teste.

```sh
composer install
php -S 127.0.0.1:8000 -t public
```

4. Abra [o painel local](http://127.0.0.1:8000). A página inicial confirma que o PHP está respondendo. A integração do painel pertence à tarefa #18.
5. Para Android, use o VS Code para editar e as ferramentas do Android para executar. A estrutura inicial ainda precisa dos arquivos nativos da #17. Consulte as opções de conexão no guia de instalação.

## Como cuidar do projeto

- Use contas fictícias. Guarde senhas, chaves, cópias do banco e configurações pessoais fora do GitHub. Arquivos `.env.example` mostram o formato esperado. Cada programa precisa receber os valores pelo método que ele suporta.
- Rode `mvn test` na pasta do Java para repetir os testes. O teste inicial é limitado. Use uma base separada se um teste alterar dados.
- Para alterar as tabelas, crie uma nova instrução de atualização do banco com o Flyway. Preserve a primeira, chamada V1.
- Envie o trabalho para revisão em `develop`, onde a equipe reúne as mudanças. A versão principal, `main`, recebe as entregas aprovadas. Só identifiquem uma versão completa após a conferência conjunta.

## Documentação para consulta

- [Campos e respostas da API](docs/api/COMUNICACAO_API_v0.1.0.md)
- [Regras de acesso e prazos](docs/api/DECISOES_DA_EQUIPE.md)
- [Arquitetura antiga](docs/arquitetura-streaming.pdf) para consulta histórica. Para tomar decisões, usem o plano atual e as tarefas da versão.
