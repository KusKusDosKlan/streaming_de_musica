# Como conferir o servidor no Azure

O Azure é o serviço da Microsoft onde a equipe testa o projeto pela internet. Chamamos essa etapa de **homologação**. Escolhemos a região Brazil South para manter os programas e o banco na mesma região.

| O que você precisa fazer? | Por onde começar |
| --- | --- |
| Ligar o banco para uma aula | [Escolha o turno e confira a execução](TURNOS.md) |
| Ver quanto ainda pode gastar | [Compare os horários e confira o consumo](CUSTOS.md) |
| Ensaiar a recuperação do banco e das músicas | [Teste sem alterar o servidor](RECUPERACAO.md) |
| Entender onde cada programa funciona | [Veja o caminho de um pedido](../../docs/GITHUB-VS-SERVIDOR.md) |
| Estudar em casa com o Azure desligado | [Use o banco no Windows](../windows/README.md) |

O MySQL 8.4 fica em um computador alugado no Azure, chamado **máquina virtual (VM)**. O Podman mantém o banco em um ambiente separado, sem precisar de uma conta administradora do computador. O modelo da máquina é D2as v4. Usamos essa solução porque a opção de banco administrado pela Microsoft não estava disponível na assinatura nessa região. O computador do laboratório pode ficar desligado.

## Conferir o ambiente existente sem reinstalar

No portal, confirme a assinatura da equipe. Abra o terminal do Azure (Cloud Shell), escolha Bash e entre na pasta principal do projeto. O terminal precisa ter uma cópia dos arquivos. Execute um comando por vez. Não compartilhe a saída completa.

```bash
bash infra/azure/hml.sh verificar
bash infra/azure/hml.sh testar
```

- `verificar` lista o que já existe e confere se a parte da rede chamada `snet-apps` foi reservada para os aplicativos na região correta. Pode manter a antiga `snet-mysql`.
- `testar` espera que a página de demonstração responda com sucesso (código 200) por uma conexão protegida (HTTPS). Também confere se o painel tem acesso interno e exige conexão segura. Ainda é preciso entrar com uma conta e fazer uma consulta real ao banco.
- Se algo falhar, pare. Com o titular da conta, confira o histórico de instalação, a lista de serviços, o cofre de senhas e os gastos. Retirar um item do modelo não apaga recursos existentes. Não reinstale, não exclua o grupo e não reutilize a senha administrativa no computador local.

## Só para quem vai preparar um ambiente novo

O **Bicep** é um arquivo de instruções que descreve quais serviços o Azure deve criar. O modelo desta pasta prepara os seguintes serviços.

| Serviço | Para que serve e como está configurado no modelo |
| --- | --- |
| Container Apps | Executa uma página pública de exemplo e um painel interno na rede existente. Usa o plano por consumo, com zero ou uma cópia de cada programa. A versão da demonstração da Microsoft fica fixa. Cada programa tem identidade própria e começa sem permissões extras. |
| Blob Storage | Guarda arquivos em `audio` e `capas`. Usa cópias locais redundantes (LRS), conexão protegida, histórico de versões e recuperação de itens apagados por sete dias. Exige autorização e bloqueia acesso anônimo e por chave compartilhada. |
| Registro de imagens | Guarda os pacotes dos programas no plano Basic, com o usuário administrador desativado. |
| Key Vault | Guarda segredos. Cada função recebe apenas as permissões necessárias. |
| Log Analytics | Guarda registros de funcionamento por 30 dias. A meta diária de 0,1 GB para os registros pode ser ultrapassada antes do corte. |

A VM, o banco, suas contas, seu endereço privado e os turnos foram preparados à parte. O modelo não os recria. Enviar estes arquivos ao GitHub não instala programas no Windows nem publica o sistema no Azure.

### Antes de executar uma instalação nova

1. Fora do Azure, use Bash com jq, ferramenta que lê dados estruturados. Rode `bash infra/azure/test-hml.sh` para simular as respostas sem gastar créditos. Verifique os comandos com ShellCheck. Confira se o modelo pode ser traduzido pelo Azure com `az bicep build --file infra/azure/servicos.bicep --stdout > /dev/null`. Repita com `alertas.bicep`.
2. Confira permissões, saldo e custos. A rede `vnet-streaming-hml` precisa ter `snet-apps` livre na faixa `10.40.0.0/23`, reservada para `Microsoft.App/environments`. Para uma instalação nova, `bash infra/azure/hml.sh prever` mostra o plano. O programa recusa mudanças ou exclusões de recursos existentes e planos sem criações.
3. **A próxima ação pode gerar cobrança.** Com autorização do titular para criar os serviços e expor a página de teste, `bash infra/azure/hml.sh instalar` repete a previsão e pede confirmação. Em caso de falha, confira o que já foi criado antes de prosseguir. A opção `alertas` cria um orçamento para o grupo. Confira primeiro se já há alertas na assinatura.

## Quando a etapa estará concluída?

A [tarefa #46](https://github.com/KusKusDosKlan/streaming_de_musica/issues/46) organiza o plano. Até **20/01/2027**, a equipe deve comprovar o funcionamento do sistema integrado.

- **#47** — Publicar as versões revisadas. Testar login, consulta ao banco por conexão protegida, envio de e-mail, acesso às músicas, avanço na faixa e conversa em tempo real. O PHP usa somente a API Java.
- **#48** — Guardar uma cópia protegida fora da VM. Restaurá-la em ambiente separado, conferir se cada faixa aponta para o arquivo certo e medir quanto tempo levou.
- **#49** — Instalar o aplicativo no Android e testar com dados móveis. Abrir o site em outra rede. Em um teste combinado, parar e iniciar a VM. Confirmar que as consultas voltam a funcionar sem repetir gravações.

Registre data, ambiente, responsável, resultado e o código da versão testada no GitHub (SHA). Oculte senhas e dados pessoais.
