# Custos de homologação com MySQL local

Brazil South · 17/12/2026 · referência de 30 dias

O ambiente usa Container Apps e registro Basic. A tentativa de criar MySQL Flexible Server foi recusada. O modelo revisado não cria MySQL, VM, DNS de banco nem Relay no Azure. O PC dedicado usa MySQL Community Server. Os créditos das assinaturas individuais são separados.

| Componente | Como conferir |
| --- | --- |
| MySQL no PC | US$ 0 de banco no Azure. Energia, internet, manutenção e cópia externa dependem do laboratório. |
| Ponte | US$ 0 de Relay enquanto não houver recurso. Se aprovada, calcular horas de conexão, volume de dados e tarifa regional antes de ativar. |
| Aplicativos e rede | Conferir consumo de CPU, memória, requisições, balanceador, IPs e transferência de dados inclusive no grupo gerenciado. Escalar a zero não elimina todos esses custos. |
| Outros serviços | Conferir registro Basic, Blob e versões, logs, cofre e eventual zona DNS remanescente. Confirmar franquias e validade na assinatura. |

A estimativa de referência do levantamento anterior da equipe foi **US$ 9,62 por 30 dias** sem banco gerenciado e sem ponte, considerando as franquias então observadas. Não é medição atual nem teto. O inventário, as franquias e a fatura têm precedência. A estimativa antiga de uma instalação com MySQL gerenciado não se aplica a esta etapa.

## Acompanhamento

1. J1 e J4 conferem com o titular o consumo e a previsão em **Cost Management → Análise de custos**, por assinatura, agrupados por serviço. Comparar o mês corrente e os últimos 30 dias. Registrar só agregados, sem dados pessoais ou de cobrança.
2. Conferir se os alertas existentes cobrem a assinatura e os grupos gerenciados. O orçamento envia avisos e não corta o consumo. Não criar outro orçamento para substituir o da assinatura.
3. Comparar a previsão com o crédito até 03/02/2027 antes de aprovar a ponte. Após os testes, encerrar conexões ociosas e conferir a medição. O titular decide sobre desligamento após preservar dados e validar a recuperação.

[Calculadora](https://azure.microsoft.com/pt-br/pricing/calculator/) · [Container Apps](https://azure.microsoft.com/pt-br/pricing/details/container-apps/) · [Rede gerenciada](https://learn.microsoft.com/azure/container-apps/custom-virtual-networks#managed-resources) · [Relay](https://azure.microsoft.com/pt-br/pricing/details/service-bus/) · [Orçamentos](https://learn.microsoft.com/azure/cost-management-billing/costs/tutorial-acm-create-budgets)
