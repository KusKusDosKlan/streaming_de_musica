# Estimativa de custo mensal do ambiente de homologação

Brazil South · USD · cenário de 30 dias (720 horas) · 16/12/2026

O cenário com a franquia de MySQL disponível soma **US$ 31,50**. Com o banco a preço de lista, o total estimado é **US$ 63,69**. Confirmar franquias e saldo na assinatura escolhida antes da instalação. Valores simulados, sem leitura da fatura.

| Componente | Volume e tarifa considerados | USD em 30 dias |
| --- | --- | ---: |
| Balanceador Standard | 720 h × 0,025 e 20 GB × 0,005, até cinco regras | 18,10 |
| Dois IPv4 públicos Standard | 2 × 720 h × 0,005 | 7,20 |
| Registro de imagens Basic | 30 dias × 0,1666 | 5,00 |
| DNS privado | Uma zona e 100 mil consultas | 0,54 |
| Blob Hot LRS | 10 GB, 50 mil leituras e 5 mil escritas | 0,39 |
| Container Apps | 90 h de Java, 30 h de PHP, 110 mil solicitações | 0,27 |
| Key Vault | Mil operações simples | < 0,01 |
| Logs e saída de internet | 1 GB de logs de análise e 20 GB de saída dentro das franquias | 0,00 |
| MySQL B1ms | 720 h × 0,035 e 32 GB × 0,2185, sem excedente de backup | 0,00 ou 32,19 |

Os totais usam valores antes do arredondamento. Container Apps considera 189 mil vCPU-segundos e 378 mil GiB-segundos de uso ativo, sem tempo ocioso cobrado, com a franquia mensal disponível. O balanceador e os IPs podem continuar gerando custo quando as réplicas chegam a zero. Eles ficam no grupo gerenciado pelo Azure. O registro Basic foi orçado pelo valor integral. A oferta estudantil menciona um registro Standard e requer conferência da elegibilidade desse SKU.

Para dois meses completos, prever aproximadamente US$ 63,00 ou US$ 127,38, respectivamente. Recalcular pelos dias efetivos, mudanças de mês e franquias restantes. Não somar créditos de outras assinaturas. A previsão não inclui tributos, SMTP pago, domínio próprio, cópias extras, restauração temporária, builds, operações adicionais, variação de tráfego ou cotas consumidas por outros projetos.

## Fontes

- [API oficial de preços de varejo](https://learn.microsoft.com/rest/api/cost-management/retail-prices/azure-retail-prices) com valores de consumo em USD, região brazilsouth e medidores globais de DNS e balanceador.
- [Rede personalizada do Container Apps e recursos gerenciados](https://learn.microsoft.com/azure/container-apps/custom-virtual-networks#managed-resources).
- [Franquias do Azure for Students](https://azure.microsoft.com/pt-br/free/students/), [Container Apps](https://azure.microsoft.com/pt-br/pricing/details/container-apps/), [Monitor](https://azure.microsoft.com/pt-br/pricing/details/monitor/) e [largura de banda](https://azure.microsoft.com/pt-br/pricing/details/bandwidth/).
