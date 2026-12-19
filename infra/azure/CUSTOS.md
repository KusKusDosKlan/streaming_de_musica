# Quanto custa usar o banco do projeto?

Estimativa de 18/12/2026 para a região Brazil South. Valores em dólares americanos para 30 dias.

**Uma aula inteira custa cerca de US$ 0,47 de processamento.** Uma tarde completa custa US$ 0,82. Se você começar às 15h e parar às 18h, a estimativa cai para US$ 0,46.

## Como ler a conta

O banco roda em um computador alugado, chamado máquina virtual ou VM. O Azure mostrou US$ 111,69 por 730 horas para o modelo Linux Standard_D2as_v4. Dividindo um pelo outro, chegamos a US$ 0,153 por hora. Para calcular o custo de uma aula, multiplique 185 minutos por US$ 0,153 e divida por 60. Arredonde apenas o resultado final.

Na tabela, a terceira coluna mostra só o uso do computador. A última soma a estimativa anterior dos outros serviços. Ainda há despesas a conferir.

| Uso em um mês | Horas | Uso da VM | Subtotal estimado¹ |
| --- | ---: | ---: | ---: |
| 60 horas | 60h00 | US$ 9,18 | US$ 18,80 |
| 20 aulas | 61h40 | US$ 9,44 | US$ 19,06 |
| 10 aulas e 10 tardes completas | 84h10 | US$ 12,88 | US$ 22,50 |
| 20 tardes completas | 106h40 | US$ 16,32 | US$ 25,94 |
| 20 dias com os dois turnos, descontando a pausa | 168h20 | US$ 25,76 | US$ 35,38 |
| 30 dias sem desalocar | 720h00 | US$ 110,16 | US$ 119,78 |

¹ Referência histórica de US$ 9,62 para os demais serviços por 30 dias. É uma hipótese para planejamento. Ainda podem incidir disco, automação, transferência, backup, impostos e uso além das franquias. Não somar a referência aos valores medidos dos mesmos serviços.

## Exemplo para 20 aulas

Separe **US$ 20,06** como ponto de partida. São US$ 9,44 pelo uso da VM, US$ 9,62 pelos demais serviços estimados e US$ 1,00 de margem para as duas rotinas automáticas do Logic Apps. A fatura pode variar. Vinte tardes completas já passam de US$ 15 só de processamento. Em 30 dias sem desligar, o processamento sozinho ultrapassa US$ 100.

## Como evitar surpresas

1. No fim de cada [turno](TURNOS.md), procure **Parada (desalocada)**. Isso significa que o Azure liberou o computador. O disco de 64 GiB continua guardando os dados e pode ter cobrança. Confira a franquia do disco P6 e sua validade. As horas gratuitas da série B não cobrem a série D usada aqui.
2. Abra **Cost Management → Análise de custos**. Selecione a assinatura correta. Cada aluno tem seu próprio saldo. Compare o mês atual e os últimos 30 dias por serviço, incluindo o grupo que o Azure criou para os aplicativos.
3. Confira processamento dos aplicativos, armazenamento de músicas e cópias, rede, envio de dados e automações. A VM não tem endereço público próprio. O serviço que distribui as conexões pode ter um endereço cobrado separadamente.
4. Procure também o registro de pacotes dos programas (ACR Basic), o cofre de senhas, o histórico de funcionamento e eventuais cobranças por nomes de rede (DNS). Substitua estimativas pelos valores reais. Anote só os totais.
5. Um alerta de orçamento avisa quando o consumo sobe. Ele não corta o serviço. Após a apresentação, combine com o titular o que desligar e preserve os dados antes de encerrar recursos.

[Estados de cobrança](https://learn.microsoft.com/pt-br/azure/virtual-machines/states-billing) · [Discos](https://azure.microsoft.com/pt-br/pricing/details/managed-disks/) · [Logic Apps](https://azure.microsoft.com/pt-br/pricing/details/logic-apps/) · [Calculadora](https://azure.microsoft.com/pt-br/pricing/calculator/) · [Turnos](TURNOS.md)
