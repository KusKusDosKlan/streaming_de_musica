# Integração contínua com GitHub Actions

Quando você envia uma mudança para revisão, o GitHub cria máquinas temporárias e executa os comandos do [workflow](../.github/workflows/ci.yml). Essa integração contínua (CI) ajuda a decidir se a mudança está pronta. O fluxo termina nas verificações. Ele não faz merge, deploy ou alterações no Azure.

## Usar na próxima PR

1. Crie sua branch a partir de uma versão de `develop` que já contenha o workflow. Faça o commit e o push.
2. Abra uma PR para `develop`. Para uma entrega de versão, use `develop` → `main`. O arquivo do workflow precisa estar presente na versão testada.
3. Em **Checks**, escolha um job e expanda a etapa com erro. A aba [Actions](https://github.com/KusKusDosKlan/streaming_de_musica/actions) também mostra o histórico, os logs e o resumo de cada execução.
4. Reproduza o problema, corrija na mesma branch e faça outro push. A PR será atualizada. Confira se o último commit corresponde ao que você revisou.
5. Registre no checklist coletivo o SHA da PR, o link da execução, os resultados e o que ficou pendente. A aprovação humana continua em **Files changed → Review changes**.

Uma PR aberta antes da criação do workflow precisa incorporar a mudança na sua branch e receber uma atualização para disparar a CI. Para executar manualmente, depois que o arquivo também estiver na branch padrão `main`, abra **Actions → CI do streaming → Run workflow**, escolha uma branch que contenha o arquivo e confirme. Para repetir uma execução existente após uma falha de rede, use **Re-run failed jobs**.

## Ler os resultados

| Job | O que acontece | O que conferir |
| --- | --- | --- |
| Java e MySQL | Instala JDK 17, executa `mvn clean verify`, inicia o JAR e consulta `/actuator/health` na porta 18080. | Veja a contagem de testes do Maven e procure o estado `UP`. Isso não comprova que todos os fluxos de negócio funcionam. |
| PHP e Composer | Valida o manifesto, instala as dependências sem plugins ou scripts, verifica a plataforma e usa `php -l` em cada arquivo de `app/`, `config/` e `public/`. | Erro de sintaxe indica arquivo e linha. A interface e as chamadas à API exigem testes próprios. |
| Mobile | Valida o script de tipos. Com `package-lock.json`, roda `npm ci`, `npm run typecheck` e, se existir o script, `npm test`. | Leia o resumo. Um job verde pode cobrir apenas o manifesto. Não gera APK nem executa o emulador. |
| Documentação | O [script Python](../.github/scripts/verificar_docs.py) lê o README e este guia. | Verifica caminhos relativos, âncoras simples no próprio documento, títulos e fechamento de blocos de código. Não consulta sites externos nem valida todas as formas de Markdown. |

O job Java inicia dois contêineres descartáveis. O Mailpit recebe conexões de e-mail de teste sem enviar mensagens para fora. O MySQL 8.4 fornece um banco isolado. O GitHub escolhe uma porta livre por serviço e a etapa de configuração escreve a URL do banco e os dados de conexão SMTP em `GITHUB_ENV` para os passos seguintes. A aplicação usa esse endereço, o banco vazio `streaming_ci` e um usuário de teste. Ao iniciar, o Spring executa as migrações Flyway configuradas no projeto. A CI exige que a aplicação, o banco e o SMTP respondam com estado `UP`. Isso confirma a conexão ao SMTP, sem testar a entrega de uma mensagem. Nunca use credenciais de produção aqui.

O painel usa PHP 8.2 ou superior e Composer 2 disponíveis na imagem Ubuntu. Sem `composer.lock`, o Composer resolve as versões permitidas a cada instalação. Quando a equipe versionar o lock, o mesmo comando usará as versões registradas.

Node 24 é a escolha inicial da CI. Na [tarefa de preparação do Android](https://github.com/KusKusDosKlan/streaming_de_musica/issues/17), confirme a versão compatível com o template. Sem Gradle Wrapper e sem lock, o job registra a validação parcial. Se o Android ganhar `android/gradlew` sem lock npm, o job falha para evitar que o projeto passe a pular os testes em silêncio. Se a equipe escolher outro gerenciador, ajuste também o workflow.

## Criar um workflow do zero

Para praticar, use um repositório de teste com um README. Salve este exemplo em `.github/workflows/exemplo.yml`. Use espaços na indentação e mantenha as etapas do mesmo nível alinhadas.

```yaml
name: Primeiro teste
on:
  pull_request:
    branches: [main]
permissions:
  contents: read
jobs:
  conferir:
    runs-on: ubuntu-24.04
    steps:
      - uses: actions/checkout@d23441a48e516b6c34aea4fa41551a30e30af803 # v6
        with:
          persist-credentials: false
      - name: Conferir se o README tem conteúdo
        run: test -s README.md
```

- `name` é o nome visível em Actions. `on` escolhe o evento. Em `pull_request`, `branches` indica a branch de destino.
- `permissions` limita o token do workflow à leitura de conteúdo. `actions/checkout` baixa os arquivos e `persist-credentials: false` evita manter a credencial no Git local.
- `jobs` agrupa tarefas. Cada job usa uma máquina definida por `runs-on`. Os quatro jobs deste projeto podem rodar em paralelo porque são independentes.
- `steps` lista as etapas em ordem. `uses` executa uma ação reutilizável. O texto depois de `@` fixa uma revisão da ação. `run` executa um comando. O código de saída zero indica sucesso.
- `defaults.run.working-directory` escolhe em qual pasta os comandos do módulo começam. `env` define variáveis e `services` cria serviços temporários.
- `if` decide se uma etapa roda. A preparação mobile escreve `pronto=true` em `GITHUB_OUTPUT` e as etapas seguintes consultam essa saída. `GITHUB_STEP_SUMMARY` adiciona uma observação ao resumo.
- `timeout-minutes` limita a duração de cada job. `concurrency` cancela uma execução antiga quando outro commit chega à mesma PR.

Para ver uma falha, troque `README.md` por `ARQUIVO_INEXISTENTE.md` no exemplo e abra uma PR de teste. O comando `test -s` falha se o arquivo não existe ou está vazio. Corrija o caminho na mesma branch e compare as duas execuções em **Checks**.

## Reproduzir e ampliar a CI

Siga o [guia do ambiente local](ambiente/EXECUCAO_LOCAL.md) para preparar os serviços. Comece na raiz do repositório e execute cada linha em Bash. Os parênteses mantêm a pasta original ao final de cada comando.

```bash
(cd api-java-backend && mvn clean verify)
(cd admin-panel-php && composer validate --no-check-publish && composer install --no-plugins --no-scripts && composer check-platform-reqs)
(cd admin-panel-php && find app config public -type f -name '*.php' -print0 | xargs -0 -r -n1 php -l)
python3 .github/scripts/verificar_docs.py
# Após a inclusão do package-lock.json
(cd mobile-app-reactnative && npm ci && npm run typecheck && npm test --if-present)
```

Para conferir a inicialização Java local, siga as instruções do guia para iniciar a API com banco de teste e Mailpit e consultar a saúde na porta local configurada. O comando Maven sozinho não executa a consulta HTTP adicional da CI.

Para praticar a [validação da tarefa 20](https://github.com/KusKusDosKlan/streaming_de_musica/issues/20) em uma branch descartável, adicione um link para um arquivo inexistente ao fim do README. Rode o script Python e observe o erro. Publique a alteração só na branch de teste, abra uma PR em rascunho e guarde o link da execução com falha. Remova a linha, repita o teste e faça um novo commit. Registre também a execução corrigida. Não integre a falha à branch de destino.

Para acrescentar uma verificação ao projeto, teste o comando localmente e adicione um passo com `name` e `run` ao job correspondente. Use um job separado se precisar de outro ambiente. Preserve nomes de jobs obrigatórios e evite filtros de caminhos que impeçam a execução em certas PRs. Só torne um job obrigatório depois de confirmar que ele passa quando deve e bloqueia a falha esperada.

Referências úteis: [sintaxe do workflow](https://docs.github.com/pt/actions/reference/workflows-and-actions/workflow-syntax) e [fluxo de revisão da equipe](FLUXO-DE-EQUIPE.md).
