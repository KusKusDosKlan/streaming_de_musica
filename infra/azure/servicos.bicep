// Instalação inicial de homologação. Há custos mesmo sem tráfego.
// O MySQL 8.4 roda em uma VM Linux privada, preparada fora deste modelo.
var local = 'brazilsouth'
var sufixo = uniqueString(resourceGroup().id)
var tags = {
  projeto: 'streaming'
  ambiente: 'hml'
}
resource rede 'Microsoft.Network/virtualNetworks@2024-05-01' existing = {
  name: 'vnet-streaming-hml'
}

resource cofre 'Microsoft.KeyVault/vaults@2023-07-01' = {
  name: 'kvstm${sufixo}'
  location: local
  tags: tags
  properties: {
    tenantId: tenant().tenantId
    sku: {
      family: 'A'
      name: 'standard'
    }
    enableRbacAuthorization: true
    enableSoftDelete: true
    softDeleteRetentionInDays: 14
  }
}

resource midias 'Microsoft.Storage/storageAccounts@2023-05-01' = {
  name: 'ststm${sufixo}'
  location: local
  tags: tags
  kind: 'StorageV2'
  sku: {
    name: 'Standard_LRS'
  }
  properties: {
    accessTier: 'Hot'
    minimumTlsVersion: 'TLS1_2'
    supportsHttpsTrafficOnly: true
    allowBlobPublicAccess: false
    allowSharedKeyAccess: false
    defaultToOAuthAuthentication: true
  }
}
resource blobs 'Microsoft.Storage/storageAccounts/blobServices@2023-05-01' = {
  parent: midias
  name: 'default'
  properties: {
    isVersioningEnabled: true
    deleteRetentionPolicy: {
      enabled: true
      days: 7
    }
    containerDeleteRetentionPolicy: {
      enabled: true
      days: 7
    }
  }
}
resource containers 'Microsoft.Storage/storageAccounts/blobServices/containers@2023-05-01' = [for nome in ['audio', 'capas']: {
  parent: blobs
  name: nome
  properties: {
    publicAccess: 'None'
  }
}]

resource registro 'Microsoft.ContainerRegistry/registries@2023-07-01' = {
  name: 'acrstm${sufixo}'
  location: local
  tags: tags
  sku: {
    name: 'Basic'
  }
  properties: {
    adminUserEnabled: false
  }
}

resource ambiente 'Microsoft.App/managedEnvironments@2024-03-01' = {
  name: 'cae-streaming-hml'
  location: local
  tags: tags
  properties: {
    vnetConfiguration: {
      infrastructureSubnetId: resourceId('Microsoft.Network/virtualNetworks/subnets', rede.name, 'snet-apps')
      internal: false
    }
    appLogsConfiguration: {
      destination: 'azure-monitor'
    }
    workloadProfiles: [
      {
        name: 'Consumption'
        workloadProfileType: 'Consumption'
      }
    ]
  }
}

var apps = [
  { name: 'ca-streaming-api-hml', externa: true, cpu: '0.5', memoria: '1Gi' }
  { name: 'ca-streaming-admin-hml', externa: false, cpu: '0.25', memoria: '0.5Gi' }
]

// Imagem pública de teste da Microsoft, sem dados, chaves ou papéis concedidos.
resource testes 'Microsoft.App/containerApps@2024-03-01' = [for app in apps: {
  name: app.name
  location: local
  tags: tags
  identity: {
    type: 'SystemAssigned'
  }
  properties: {
    managedEnvironmentId: ambiente.id
    workloadProfileName: 'Consumption'
    configuration: {
      activeRevisionsMode: 'Single'
      ingress: {
        external: app.externa
        targetPort: 80
        allowInsecure: false
        transport: 'auto'
      }
    }
    template: {
      containers: [
        {
          name: 'teste'
          image: 'mcr.microsoft.com/k8se/quickstart@sha256:3a4d93c34c6753f24765ab17a36f1754aee9b02082b7d9553d17697b9e8252c4'
          resources: {
            cpu: json(app.cpu)
            memory: app.memoria
          }
        }
      ]
      scale: {
        minReplicas: 0
        maxReplicas: 1
      }
    }
  }
}]

output urlTeste string = 'https://${testes[0].properties.configuration.ingress.fqdn}'
output registroImagens string = registro.properties.loginServer

resource logs 'Microsoft.OperationalInsights/workspaces@2023-09-01' = {
  name: 'logs-streaming-hml'
  location: local
  tags: tags
  properties: {
    retentionInDays: 30
    sku: {
      name: 'PerGB2018'
    }
    workspaceCapping: {
      dailyQuotaGb: json('0.1')
    }
  }
}

resource diagnostico 'Microsoft.Insights/diagnosticSettings@2021-05-01-preview' = {
  name: 'sistema'
  scope: ambiente
  properties: {
    workspaceId: logs.id
    logs: [
      {
        category: 'ContainerAppSystemLogs'
        enabled: true
      }
    ]
  }
}
