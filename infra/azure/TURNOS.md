# Como ligar e desligar o banco da equipe

O banco MySQL funciona em um computador virtual alugado no Azure, chamado **VM**. Quando ele está desligado, as telas que precisam consultar o banco ficam sem esses dados. Os horários abaixo só controlam esse computador. Veja também os [custos](CUSTOS.md) e a [visão geral do servidor](README.md).

## Escolha o turno de hoje

Envie só uma das frases abaixo no chat do projeto. Use o horário de Brasília.

| Frase | Quando começa | Quando termina |
| --- | --- | --- |
| `Servidor aula normal` | Às 18h40. Se a aula já começou, ao receber o pedido. | 21h45 |
| `Servidor à tarde` | Ao receber o pedido, a partir das 12h40. | 18h |

Por exemplo, se pedir a tarde às 11h, o banco aguarda até 12h40. Se pedir às 15h, ele começa a ligar naquele momento. O pedido feito depois do encerramento não reserva o dia seguinte. Para trabalhar nos dois turnos, peça cada um separadamente. Haverá uma pausa das 18h às 18h40.

O assistente precisa abrir o portal com acesso autorizado e iniciar a sequência automática, chamada **fluxo**. O horário considerado é o de recebimento pelo Azure. Espere a confirmação de que o pedido apareceu no histórico. Depois disso, você pode fechar o chat. Se precisar entrar novamente, faça isso na tela da Microsoft. Nunca envie senhas ou códigos no chat.

Cada pedido vale por um dia, até 03/02/2027 inclusive. O Azure pode levar alguns minutos para ligar ou parar a VM. Sem pedido, os fluxos não iniciam o banco.

## Se você for conferir pelo portal

1. Confira a assinatura da equipe, o grupo `rg-streaming-hml` e a data. Abra o serviço Logic Apps. Para a aula escolha `servidor-aula-normal-hml`. Para a tarde escolha `servidor-tarde-hml`.
2. Abra **Histórico de execuções**. Se já houver um pedido ativo para o turno, acompanhe a execução existente. Se o pedido ainda não foi feito e você tem autorização, escolha **Executar → Executar** sem enviar dados extras. Confira início e fim.
3. Após o início, abra `vm-streaming-mysql-hml`. O estado **Em execução** confirma que o computador ligou. Para conferir o banco, a equipe precisa consultar um dado de teste. Quando o Java estiver integrado, faça essa consulta pelo sistema.
4. Antes do fim, salve o trabalho. Confira **Parada (desalocada)**, que indica que o Azure liberou o computador e parou de cobrar pelo processamento. Se a parada falhar, o operador autorizado deve usar **Parar** no portal e conferir novamente. Evite a parada forçada.
5. Registre os horários reais, o resultado e qualquer erro. Oculte dados pessoais, endereços privados de acionamento e senhas.

**Cancelar o fluxo pode cancelar a parada prevista e deixar o banco ligado.** Há uma proteção diária às 21h45. Se o desligamento da tarde falhar, a máquina pode continuar consumindo créditos até lá.

## Para quem mantém o servidor

Os números de vCPUs indicam quantos processadores virtuais a máquina tem. GiB é uma unidade de capacidade para memória e disco. A porta é o número que identifica o serviço na rede. O programa Podman isola o MySQL em um contêiner. O cron executa a rotina que o inicia quando a VM liga. O TLS protege as conexões. O acesso da aplicação serve para ler e alterar dados. Mudanças na estrutura das tabelas exigem outra conta, usada pela ferramenta Flyway.

- Brazil South, Ubuntu 24.04 LTS, Standard_D2as_v4, 2 vCPUs, 8 GiB, disco persistente P6 de 64 GiB. Sem IP público próprio. A regra de entrada permite TCP 3306 da sub-rede dos aplicativos. Ela não distingue Java e PHP. Só o Java deve receber a credencial SQL de execução.
- O MySQL 8.4 roda sem acesso de administrador ao computador. Os dados permanecem no disco quando a VM é desligada. Guarde também uma cópia em outro lugar.
- Cada fluxo tem sua própria identidade. Só pode consultar o estado, iniciar e desalocar essa VM. Operações `Microsoft.Compute/virtualMachines/read`, `instanceView/read`, `start/action` e `deallocate/action` sob esse mesmo prefixo. Sem permissão de leitura de senhas ou execução de scripts. A execução é iniciada pelo portal após entrar na conta. Não compartilhe links que deem acesso direto ao fluxo.
- O modelo de instalação dos aplicativos não recria a VM, os fluxos, as funções ou os dados. Antes de alterar a infraestrutura, preservar as definições em local autorizado, sem exportar segredos para o Git. Não reinstalar sobre o grupo existente.

## Evidências de 18/12/2026

- Na VM, o teste inicial de leitura e escrita temporária passou. A conexão TCP com TLS funcionou e a conexão sem TLS foi recusada.
- Na primeira partida, o Podman tentou reutilizar informações temporárias da execução anterior. Agora o computador recria a pasta temporária ao ligar e mantém os dados do banco. Após desalocação, o fluxo da tarde iniciou a VM e a validação separada confirmou versão 8.4, `SELECT 1`, TLS obrigatório, restrição da conta da API, cron e escuta privada na porta 3306.
- O fluxo da aula entrou em espera. Ambas as execuções de teste foram canceladas de propósito. A parada pelo portal terminou em **Parada (desalocada)**. Ainda é preciso observar o ciclo automático completo de cada turno, incluindo a ação de desalocação.
- A página HTTPS é de demonstração. O Java ainda precisa localizar o banco pelo nome, verificar o certificado, receber a senha pelo cofre e aplicar as mudanças nas tabelas. Testar reconexão, restauração de uma cópia em ambiente separado e acesso por outra rede. Simular 50 entradas simultâneas com contas fictícias. Medir erros, uso de processador, memória, conexões e o tempo em que 95% dos pedidos terminam (p95).

## Conferir um dia em que os dois turnos foram pedidos

No terminal Bash do Azure, confira primeiro a assinatura da equipe. Com Python 3.11 ou mais recente e o programa de linha de comando do Azure (Azure CLI), execute na raiz do projeto após as 22h de Brasília. Troque a data pelo dia do teste.

```bash
python3 infra/azure/conferir_turnos.py 2026-12-18
```

O programa apenas consulta o histórico e o estado atual. Procura duas partidas e duas desalocações bem-sucedidas. Considera até 15 minutos para a conclusão das ações agendadas e aceita um pedido da tarde a partir de 12h40. Essa margem serve para a conferência. Se faltar um evento, sobrar uma ação ou a VM estiver ligada agora, confira no portal. Um dia com apenas um turno exige conferência manual.

Mesmo com horários compatíveis, abra o histórico de **cada fluxo** e confira quem iniciou e encerrou a VM. A proteção diária também pode ter desligado a máquina. Anote a data, os quatro horários em Brasília, o resultado de cada fluxo e o estado atual. Registre à parte a consulta ao banco. Não copie o histórico bruto.

Para testar a lógica sem conta ou conexão, rode `python3 infra/azure/test_turnos.py`. Os horários desse teste são fictícios.

## Resultado conferido no portal em 19/12/2026

O histórico de atividades da VM registrou estas operações em 18/12, no horário de Brasília. São horários em que o Azure confirmou o sucesso de cada operação.

| Turno | Partida | Desalocação | Origem indicada pelo Azure |
| --- | --- | --- | --- |
| Tarde | 16h51min18 | 18h00min13 | `servidor-tarde-hml` |
| Aula | 18h40min56 | 21h45min14 | `servidor-aula-normal-hml` |

Os dois fluxos terminaram com sucesso. A VM estava desalocada na consulta de 19/12. A proteção diária estava configurada para 21h45. Na interface da VM, a regra 100 liberava a porta 3306 para a rede dos aplicativos e a 110 bloqueava as demais entradas. O portal não indicava IP público na interface principal.

**Por que o conferidor pode pedir revisão nesse dia?** Antes do teste completo houve outra partida às 14h17min53 e uma parada manual com desalocação às 14h20min38. O programa sinaliza ações extras de propósito. Compare a origem e a hora de cada operação no portal antes de aceitar o resultado. Não descarte eventos para forçar um resultado positivo.

Esses horários medem o funcionamento da máquina. A equipe ainda precisa medir quando o MySQL começa a responder e conferir a reconexão da aplicação.
