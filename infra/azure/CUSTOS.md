# Custos de homologação do streaming

Brazil South · 18/12/2026 · dólares americanos · horizonte de 30 dias

A cotação do portal para Linux Standard_D2as_v4 é de US$ 111,69 por 730 horas, equivalente a US$ 0,153/h. O cálculo usa todos os minutos antes do arredondamento. A cobrança da computação pode continuar até a desalocação. Os créditos estudantis pertencem a assinaturas distintas.

| Uso em um mês | Horas | Computação da VM | Com a base anterior¹ |
| --- | ---: | ---: | ---: |
| 60 horas | 60h00 | US$ 9,18 | US$ 18,80 |
| 20 aulas | 61h40 | US$ 9,44 | US$ 19,06 |
| 10 aulas e 10 tardes completas | 84h10 | US$ 12,88 | US$ 22,50 |
| 20 tardes completas | 106h40 | US$ 16,32 | US$ 25,94 |
| 20 dias com os dois turnos sem o intervalo | 168h20 | US$ 25,76 | US$ 35,38 |
| 30 dias sem desalocar | 720h00 | US$ 110,16 | US$ 119,78 |

¹ Referência histórica de US$ 9,62 para os demais serviços por 30 dias. É uma hipótese para planejamento. Ainda podem incidir disco, automação, transferência, backup, impostos e uso além das franquias. Não somar a referência aos valores medidos dos mesmos serviços.

Uma aula das 18h40 às 21h45 custa cerca de US$ 0,47. Uma tarde das 12h40 às 18h custa US$ 0,82. Se o pedido chegar às 15h, restam três horas e a estimativa é US$ 0,46. Vinte tardes excedem a referência de US$ 15 para a VM. Manter a máquina ligada por 30 dias supera os US$ 100 de um crédito estudantil.

## Conferência de despesas

- A assinatura exibiu franquia P6. Conferir a medição do SSD Premium LRS de 64 GiB e sua vigência. As horas grátis da série B não se aplicam à D. A VM não tem IP público próprio. O IP do balanceador é um recurso separado.
- No Logic Apps Consumption, reservar até US$ 1/mês como estimativa para os turnos previstos, sem garantia de teto. Verificar execuções, ações e histórico.
- Conferir Container Apps, balanceador, ACR Basic, Blob, versões, logs, cofre, DNS residual e tráfego. O disco permanece mesmo com a CPU desalocada.
- Em **Cost Management → Análise de custos**, comparar o mês atual e os últimos 30 dias por serviço e recurso, incluindo o grupo gerenciado dos aplicativos. O orçamento avisa e não interrompe o consumo. Registrar apenas totais. Após a apresentação, preservar os dados e decidir com o titular quando encerrar os recursos.

[Estados de cobrança](https://learn.microsoft.com/pt-br/azure/virtual-machines/states-billing) · [Discos](https://azure.microsoft.com/pt-br/pricing/details/managed-disks/) · [Logic Apps](https://azure.microsoft.com/pt-br/pricing/details/logic-apps/) · [Calculadora](https://azure.microsoft.com/pt-br/pricing/calculator/) · [Turnos](TURNOS.md)
