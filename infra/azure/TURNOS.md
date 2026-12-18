# MySQL de homologação por turno

[Arquitetura](../../docs/GITHUB-VS-SERVIDOR.md) · [Custos](CUSTOS.md) · [Infraestrutura](README.md)

## Pedir uma sessão

Envie a frase sozinha no chat do projeto. Cada pedido vale para o dia em Brasília. O assistente precisa acessar o portal com uma sessão autorizada e disparar o fluxo. O Azure não escuta as conversas. Se for necessário entrar de novo, use a tela da Microsoft. Nunca envie credenciais no chat.

| Pedido | Logic App Consumption | Início | Desalocação |
| --- | --- | --- | --- |
| Servidor aula normal | `servidor-aula-normal-hml` | 18h40 ou no pedido durante a aula | 21h45 |
| Servidor à tarde | `servidor-tarde-hml` | No pedido, a partir de 12h40 | 18h00 |

Antes do início, o fluxo aguarda. Após o fim, não liga nem agenda o dia seguinte. A execução usa a hora em que o Azure recebe o pedido. Os fluxos aceitam sessões até 03/02/2027, inclusive. Cada turno precisa do próprio pedido. Entre 18h e 18h40 o banco fica indisponível. O sistema leva alguns minutos para iniciar e pode haver atraso na desalocação.

### Operação pelo portal

1. Conferir a assinatura de homologação, o grupo `rg-streaming-hml`, a data e o fluxo. Em **Histórico de execuções**, verificar se já existe um pedido para o turno. Se existir, acompanhar a execução sem disparar outra.
2. Na visão geral do fluxo habilitado, usar **Executar → Executar**, sem payload. Confirmar o novo registro e o cálculo do início e do fim. A espera ocorre no Azure mesmo com o chat fechado. Evitar compartilhar URLs de gatilhos ou saídas brutas.
3. Após o início, conferir `vm-streaming-mysql-hml` em **Em execução** e o teste de saúde do banco. Uma requisição aceita pelo Azure não prova que o MySQL já atende. Quando a API existir, exigir uma consulta real autenticada a partir dela.
4. Encerrar escritas antes do fim. Conferir **Parada (desalocada)** e o registro de atividades. Se falhar, o operador autorizado deve parar a VM pelo portal e confirmar a desalocação. Cancelar um fluxo em andamento não desliga a VM e pode cancelar a parada prevista. Não usar parada forçada.
5. Registrar turno, horário real, estado, teste e impedimentos sem segredos. Se não houver execução confirmada, comunicar a falha. Não supor que a sessão foi agendada.

O desligamento nativo diário às 21h45 é uma proteção adicional. A falha do turno da tarde pode deixar a VM cobrando até essa proteção atuar. Nenhum fluxo liga o servidor diariamente. Os horários controlam somente a VM do banco. Os aplicativos, o armazenamento e o monitoramento têm ciclos e cobranças próprios.

## Configuração implantada fora do Bicep inicial

- Brazil South, Ubuntu 24.04 LTS, Standard_D2as_v4, 2 vCPUs, 8 GiB, disco persistente P6 de 64 GiB. Sem IP público próprio. A regra de entrada permite TCP 3306 da sub-rede dos aplicativos. Ela não distingue Java e PHP. Só o Java deve receber a credencial SQL de execução.
- MySQL 8.4 em Podman sem privilégios administrativos no host, volume persistente e retomada por cron no boot. A conta de execução exige TLS e tem apenas operações de dados. Flyway exige uma credencial distinta. O disco persistente não substitui backup.
- Duas identidades gerenciadas, cada uma com função personalizada atribuída somente na VM. Operações `Microsoft.Compute/virtualMachines/read`, `instanceView/read`, `start/action` e `deallocate/action` sob esse mesmo prefixo. Sem permissão de leitura de senhas ou execução de scripts. Gatilho manual via portal autenticado, sem URL SAS compartilhada.
- O instalador de aplicativos não recria a VM, os fluxos, as funções ou os dados. Antes de alterar a infraestrutura, preservar as definições em local autorizado, sem exportar segredos para o Git. Não reinstalar sobre o grupo existente.

## Evidências de 18/12/2026

- Na VM, o teste inicial de leitura e escrita temporária passou. A conexão TCP com TLS funcionou e a conexão sem TLS foi recusada.
- A primeira retomada falhou por estado transitório do Podman. A correção recria o diretório de execução por inicialização, preservando o volume. Após desalocação, o fluxo da tarde iniciou a VM e a validação separada confirmou versão 8.4, `SELECT 1`, TLS obrigatório, restrição da conta da API, cron e escuta privada na porta 3306.
- O fluxo da aula entrou em espera. Ambas as execuções de teste foram canceladas de propósito. A parada pelo portal terminou em **Parada (desalocada)**. Ainda é preciso observar o ciclo automático completo de cada turno, incluindo a ação de desalocação.
- A página HTTPS é de demonstração. Faltam DNS e identidade TLS do servidor validados no Java, entrega do segredo pelo cofre, migrações, teste de reconexão, restauração isolada de backup, acesso externo e simulação controlada de 50 logins com contas fictícias. Medir falhas, latência p95, CPU, memória e conexões antes de afirmar que a capacidade atende à apresentação.
