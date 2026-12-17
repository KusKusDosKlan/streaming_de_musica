@description('Valor mensal na moeda de cobrança do escopo escolhido.')
@minValue(1)
param limite int

@secure()
param destinatario string

param inicio string = utcNow('yyyy-MM-01T00:00:00Z')

resource budget 'Microsoft.Consumption/budgets@2023-05-01' = {
  name: 'budget-streaming'
  properties: {
    category: 'Cost'
    amount: limite
    timeGrain: 'Monthly'
    timePeriod: {
      startDate: inicio
    }
    notifications: toObject([50, 75, 90, 100], percent => 'aviso-${percent}', percent => {
      enabled: true
      operator: 'GreaterThanOrEqualTo'
      threshold: percent
      thresholdType: 'Actual'
      contactEmails: [destinatario]
    })
  }
}
