# Homologação do streaming em Brazil South

[Planejamento #46](https://github.com/KusKusDosKlan/streaming_de_musica/issues/46) · [Publicação #47](https://github.com/KusKusDosKlan/streaming_de_musica/issues/47) · [Arquitetura](../../docs/GITHUB-VS-SERVIDOR.md) · [Estimativa](CUSTOS.md)

O instalador usa a rede existente do grupo `rg-streaming-hml`. Ele confere endereço e delegação das duas sub-redes antes de prosseguir. Não modifica a VNet e não concede papéis de acesso. Só a ação `instalar` provisiona os serviços cobrados. O comando `alertas` é independente.

## Primeira instalação

No [Azure Cloud Shell](https://shell.azure.com/) em Bash, use a cópia revisada desta branch, na raiz do repositório. Trabalhe em sessão particular com a conta do titular, sem gravação de terminal. Confira localmente se o nome e o identificador correspondem à assinatura escolhida. Não publique essa saída.

```bash
az account show --query '{nome:name,id:id}' -o table
bash infra/azure/hml.sh verificar
bash infra/azure/hml.sh prever
```

1. Conferir o saldo e a validade em Educação, as cotas de Container Apps, a disponibilidade de Standard_B1ms, os provedores registrados e o acesso para implantação no grupo e na rede. Verificar se as faixas são 10.40.0.0/23 e 10.40.2.0/24, com delegações para Microsoft.App/environments e Microsoft.DBforMySQL/flexibleServers.
2. Conferir o custo total da assinatura, inclusive o grupo de infraestrutura gerenciado pelo Azure. Se o grupo do projeto ainda não tiver orçamento e o titular quiser criar um, executar `bash infra/azure/hml.sh alertas`. O valor solicitado é mensal na moeda de cobrança. A informação de contato fica no serviço de orçamentos. O aviso não suspende recursos e o orçamento do grupo não cobre outros grupos.
3. Revisar a prévia com o titular. O instalador recusa alterações, exclusões e resultados ambíguos. Se a rede estiver ocupada ou houver outra instalação, verificar os recursos e o histórico. Não alterar as proteções para forçar nova execução.
4. Após aprovação da despesa e do endereço público de demonstração, executar `bash infra/azure/hml.sh instalar`. A ação refaz a prévia, pede confirmação local da assinatura e executa testes. Para repetir somente os testes, usar `bash infra/azure/hml.sh testar`. A instalação inicial pode levar vários minutos. Uma falha parcial pode deixar recursos cobrados. Confira Implantações e Análise de custos antes de tentar corrigir.
5. Registrar versão, data, responsável, validações e pendências na Issue, sem identificadores da conta, dados pessoais, segredos ou logs brutos. Após os testes, conferir o consumo real por serviço e a data de encerramento com o titular.

## O que a instalação prepara

- MySQL Flexible Server 8.0, B1ms, 32 GiB, backup de sete dias, DNS privado e base vazia `streaming_app`. A senha aleatória da conta de administração `hmlops` é gerada na sessão, transmitida como parâmetro seguro e armazenada no Key Vault antes da criação do banco. Os arquivos de parâmetros são temporários e privados. Não autorize leitura geral do cofre.
- Blob Storage LRS com HTTPS, acesso anônimo e chave compartilhada desativados, contêineres `audio` e `capas`, versões e retenção de exclusões por sete dias. O endpoint exige autorização e continua acessível pela rede pública. O controle de identidade é diferente de um endpoint privado.
- Registro Basic sem usuário administrador e duas identidades gerenciadas sem papéis concedidos. Container Apps em Consumption com zero a uma réplica por aplicativo. O endereço da API serve a página HTTPS de exemplo da Microsoft. A página do painel é interna. A imagem de teste usa um digest fixo e não recebe credenciais.
- Log Analytics com retenção de 30 dias e meta de 0,1 GB por dia para logs de sistema. A coleta pode exceder a meta antes do corte. Os testes leem configuração, resposta HTTPS, estado do banco e presença da base.

## Dependências para publicar a aplicação

O responsável por acesso precisa conceder leitura das imagens às identidades apropriadas e acesso restrito do Java às mídias. Antes de publicar, preparar usuário limitado de execução e usuário de migração na rede privada, validar o Flyway e o SMTP de teste, cadastrar segredos de aplicação e aprovar as imagens Java e PHP. Nunca usar a conta administrativa no Spring.

Na troca da imagem Java, ajustar a porta interna para 8080, escuta em 0.0.0.0, origem pública HTTPS e variáveis do [perfil de produção](../../api-java-backend/src/main/resources/application-prod.yml). Testar health, autenticação, painel restrito, restauração em outro servidor e APK por outra rede. Não marcar as Issues #47–49 como entregues com a página de demonstração. Se for preciso desfazer uma versão, manter as revisões conhecidas e avaliar separadamente as mudanças no banco. Não apagar o grupo compartilhado.
