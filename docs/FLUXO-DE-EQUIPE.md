# Fluxo de trabalho da equipe

Imagine que você vai dividir a lista de músicas em páginas. Primeiro abra a tarefa #15 e confira o resultado esperado. Separe suas alterações, peça a outra pessoa para testar e registre o que funcionou. Só encerre a tarefa quando todos os critérios estiverem atendidos.

## Como ler os nomes do GitHub

| Nome na tela | O que significa para a equipe |
| --- | --- |
| Issue | Tarefa com uma lista do que precisa funcionar. |
| Assignees e Reviewers | Os primeiros são responsáveis pela entrega. Os outros são convidados a revisar. Ser responsável não conta como aprovação. |
| Labels, Milestone e Project | As etiquetas descrevem o assunto. A etapa reúne as tarefas de uma versão e seu prazo. O quadro mostra o andamento. |
| Branch | Linha de trabalho separada para modificar arquivos sem afetar a versão principal. |
| Commit e SHA | Um registro das mudanças e o código que identifica essa revisão. O código permite conferir se duas pessoas testaram a mesma versão. |
| Diff | Comparação que mostra as linhas adicionadas e removidas. |
| Pull request (PR) | Pedido para a equipe revisar e integrar as mudanças. Uma PR em rascunho aparece como Draft. |
| Merge e tag | O primeiro junta as mudanças. A segunda dá um nome a uma revisão específica, como v0.1.0. |
| CI e checks | Testes que rodam automaticamente e seus resultados. |

## Quem participa

São seis pessoas. Quatro trabalham primeiro no Java da v0.1.0, incluindo Thymeleaf, e depois passam ao PHP. Duas desenvolvem o Android em paralelo. Os seis participam de todas as frentes em duplas, testes e revisões. O grupo alterna a responsabilidade por infraestrutura e CI.

A sequência, os limites e os critérios por fase estão no [plano da v0.1.0](PLANO-v0.1.0.md).

Cada tarefa deve ter uma pessoa responsável por conduzir o trabalho. Outros integrantes podem contribuir e revisar.

## Fonte das tarefas

As Issues registram o objetivo, o escopo, os critérios de aceite, as dependências e a validação esperada.

Antes de começar, siga estes passos.

1. Conferir se a tarefa já existe.
2. Ler seus critérios e documentos relacionados.
3. Confirmar o responsável e os apoios.
4. Verificar se as dependências permitem iniciar.
5. Associar a Issue à Milestone e ao Project.

I01–I16 são identificadores do roteiro. No GitHub, utilizar os números reais, como #6, #7 e #8.

## Organização do Project

| Status | Significado |
| --- | --- |
| Backlog | Tarefa registrada, aguardando definição ou dependências |
| Ready | Escopo e responsável definidos; pode começar |
| In progress | Trabalho em andamento |
| In review | Entrega disponível e aguardando revisão |
| Done | Critérios atendidos, revisão concluída e alterações integradas |

O quadro principal acompanha Issues. Os PRs permanecem vinculados às tarefas e podem ser consultados na aba Pull requests do repositório.

Usar o filtro `is:issue` na visão principal evita misturar tarefas e PRs na contagem do quadro.

## Branches

| Branch | Uso |
| --- | --- |
| `main` | Histórico principal de entregas aprovadas |
| `develop` | Integração do trabalho das equipes |
| `docs/<numero>-<assunto>` | Documentação |
| `feat/<numero>-<assunto>` | Funcionalidade |
| `fix/<numero>-<assunto>` | Correção |

Veja três nomes de linhas de trabalho.

- `docs/6-ajustes-documentacao`
- `feat/15-catalogo-paginado`
- `fix/15-validacao-paginacao`

Uma Issue pode ter mais de um PR quando a entrega precisar ser dividida.

## Início de uma tarefa

Na pasta do projeto, o primeiro comando mostra se existe trabalho pendente. Se existir, pare e guarde suas alterações. Os próximos comandos atualizam a base e abrem uma linha de trabalho para a tarefa #15.

```sh
git status
git switch develop
git pull --ff-only origin develop
git switch -c feat/15-catalogo-paginado
```

Se houver alterações locais, resolva sua situação antes de trocar de tarefa. Não descarte trabalho para atualizar a branch.

## Durante o desenvolvimento

- Trabalhar somente no escopo combinado.
- Separar commits por mudanças compreensíveis.
- Conferir `git diff` antes de adicionar arquivos.
- Adicionar explicitamente os arquivos da tarefa.
- Atualizar a documentação quando alterar rotas, campos, regras ou configuração.
- Combinar previamente alterações em arquivos compartilhados, como SecurityConfig e migrations.

Troque o caminho abaixo pelo caminho real do seu arquivo. Os comandos selecionam a mudança, registram o que você fez e enviam a linha de trabalho ao GitHub.

```sh
git add caminho/do/arquivo
git commit -m "feat(catalogo): adiciona consulta paginada de faixas"
git push -u origin feat/15-catalogo-paginado
```

Usar tipos como `feat`, `fix`, `docs`, `test`, `refactor`, `ci` e `chore` conforme a alteração.

Preserve o trabalho dos colegas. Evite o envio forçado que substitui o histórico compartilhado.

## Pull requests

Escolha `develop` como destino da PR da tarefa. Preencha os itens abaixo.

- Objetivo e resultado da alteração.
- Referência à Issue real.
- Principais mudanças e limites do escopo.
- Critérios relevantes e suas evidências.
- Passos de validação e resultados observados.
- Dependências e impactos em outras equipes.

Preencher o formulário conforme a alteração e remover blocos técnicos que não se aplicam.

Enquanto houver trabalho necessário para o aceite, manter o PR como Draft. Quando estiver pronto, solicitar revisão e mover a Issue para In review.

Não registrar como realizado um teste que não foi executado.

## Fechamento de um dia de desenvolvimento

1. Publique a branch da tarefa com o número da Issue. Para uma alteração ainda sem commit, forneça o diff autorizado e a base no canal de trabalho. Alterações salvas apenas no computador ficam fora do fechamento.
2. Confira o que mudou desde a última entrega, o autor, a Issue e o destino. Preserve os commits publicados. Use [Conventional Commits](https://www.conventionalcommits.org/pt-br/v1.0.0/) nos novos commits e no título da PR. Separe mudanças independentes.
3. Execute os testes aplicáveis e registre comando, resultado e pendências. Para a mesma branch e destino, atualize a PR existente. Havendo trabalho incompleto ou validação bloqueada, abra como Draft. Sem diferenças, dispense commit e PR.
4. Compare o SHA da versão revisada com a ponta atual. Se mudar, confira o novo diff antes de aprovar. A equipe decide o merge. Nenhum fechamento diário autoriza integrar diretamente em `develop` ou `main`, publicar no Azure ou criar tag.

Exemplo de registro que acompanha a entrega

> #15 · feat/15-catalogo-paginado · implementei a paginação · teste de página vazia passou · falta testar 403.

## Revisão

Outra pessoa confere o diff e as evidências relevantes antes do merge.

Se a API mudar uma resposta, quem usa essa resposta no painel e no aplicativo também deve testá-la.

Na documentação inicial da API, registrar a concordância de representantes de PHP e mobile.

O arquivo CODEOWNERS indica quem cuida de cada pasta e ajuda a solicitar revisões por área. Ele não substitui os critérios específicos de revisão da Issue.

Cada revisor lê o diff, testa o que for pertinente e usa **Files changed → Review changes → Approve → Submit review** na própria conta se concordar. Descreva na revisão o que conferiu. O autor da PR precisa de outro integrante para aprová-la. Em caso de problema, registre o ajuste necessário.

O GitHub considera o envio de revisão uma [contribuição de perfil](https://docs.github.com/pt/account-and-profile/reference/profile-contributions-reference). Ler em silêncio ou citar um nome na descrição não envia a revisão. O mantenedor pode preencher a tabela de créditos da PR com o link da aprovação real e o SHA correspondente. Preserve a autoria dos commits. Use [Co-authored-by](https://docs.github.com/en/pull-requests/committing-changes-to-your-project/creating-and-editing-commits/creating-a-commit-with-multiple-authors) somente para trabalho realmente coescrito.

Os times de revisão propostos seguem `main`. Verifique na organização se `java-php` e `mobile` estão visíveis e possuem acesso de escrita. As solicitações automáticas usam o [CODEOWNERS da branch de destino](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/about-code-owners). Ao propor uma mudança de responsáveis, confira manualmente os revisores dessa PR.

## Aceite e fechamento

Marcar cada critério somente após verificar sua condição completa.

Documentação pronta não comprova endpoint funcionando. Teste unitário não comprova integração com banco ou cliente.

Depois que outra pessoa revisar e a mudança entrar em `develop`, siga estes passos.

1. Conferir os critérios restantes.
2. Registrar o link do PR e o resultado da validação na Issue.
3. Fechar a tarefa quando seu escopo estiver concluído.
4. Atualizar o status do Project.

Como main é a branch padrão, não depender de `Closes #numero` em PR para develop para fechar automaticamente a Issue. O fechamento pode ser feito manualmente após o aceite.

Um PR parcial não encerra a tarefa inteira.

## Milestones e versões

A Milestone agrupa tarefas de uma entrega. Commits e PRs registram a evolução dos arquivos.

Não criar uma versão numerada para cada Issue.

Na v0.1.0, a fundação será considerada pronta após a validação integrada prevista na Issue #21.

Após a conferência final, a equipe pode seguir esta ordem.

- Integrar a entrega aprovada em main.
- Identificar o commit com a tag v0.1.0.
- Publicar notas do que funciona e das limitações.

Atualizar documentação em main antes disso não significa que a versão funcional esteja concluída.

## Validação mínima

| Alteração | Conferência esperada |
| --- | --- |
| Documentação | Conteúdo, exemplos, caminhos e apresentação |
| Regra Java | Casos de sucesso e falha relevantes |
| API | Entrada, resposta, erro e permissão |
| Banco | Migration e restrições em base de teste |
| PHP/mobile/web | Fluxo afetado e tratamento de falhas |
| Infraestrutura | Comandos e configuração reproduzíveis |

Enquanto não houver CI, registrar as verificações locais. Quando os checks forem configurados, mantê-los alinhados aos testes que realmente existem.

## Configuração e dados

Não versionar senhas, tokens, dados pessoais, backups ou dependências instaladas.

Usar dados fictícios e bases separadas para testes que alteram registros.

O painel PHP acessa a API, sem conexão direta ao MySQL. Alterações do banco entram em novas migrations.

## Documentos relacionados

- [Escopo do projeto](ESCOPO_DO_PROJETO.md)
- [Documentação da API](api/api-contratos.md)
- [Decisões da equipe](api/DECISOES_DA_EQUIPE.md)
- [CODEOWNERS](../.github/CODEOWNERS)
- [GitHub e servidor](GITHUB-VS-SERVIDOR.md)
