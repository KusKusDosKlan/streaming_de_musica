// Instalação inicial de homologação. Há custos mesmo sem tráfego.
@secure()
@minLength(24)
param senhaAdmin string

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

// Nenhum aplicativo recebe a senha administrativa.
resource admin 'Microsoft.KeyVault/vaults/secrets@2023-07-01' = {
  parent: cofre
  name: 'mysql-hml-admin'
  properties: {
    value: senhaAdmin
  }
}
resource zona 'Microsoft.Network/privateDnsZones@2020-06-01' = {
  name: 'stm${sufixo}.private.mysql.database.azure.com'
  location: 'global'
  tags: tags
}
resource link 'Microsoft.Network/privateDnsZones/virtualNetworkLinks@2020-06-01' = {
  parent: zona
  name: 'link-streaming'
  location: 'global'
  properties: {
    registrationEnabled: false
    virtualNetwork: {
      id: rede.id
    }
  }
}

resource mysql 'Microsoft.DBforMySQL/flexibleServers@2023-12-30' = {
  name: 'mysql-stm-${sufixo}'
  location: local
  tags: tags
  sku: {
    name: 'Standard_B1ms'
    tier: 'Burstable'
  }
  properties: {
    createMode: 'Default'
    version: '8.0.21'
    administratorLogin: 'hmlops'
    administratorLoginPassword: senhaAdmin
    storage: {
      storageSizeGB: 32
      autoGrow: 'Disabled'
    }
    backup: {
      backupRetentionDays: 7
      geoRedundantBackup: 'Disabled'
    }
    highAvailability: {
      mode: 'Disabled'
    }
    network: {
      delegatedSubnetResourceId: resourceId('Microsoft.Network/virtualNetworks/subnets', rede.name, 'snet-mysql')
      privateDnsZoneResourceId: zona.id
    }
  }
  dependsOn: [link, admin]
}

resource base 'Microsoft.DBforMySQL/flexibleServers/databases@2023-12-30' = {
  parent: mysql
  name: 'streaming_app'
  properties: {
    charset: 'utf8mb4'
    collation: 'utf8mb4_unicode_ci'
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
output hostMysql string = mysql.properties.fullyQualifiedDomainName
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
