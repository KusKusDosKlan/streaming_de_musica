#!/usr/bin/env bash
# Azure Cloud Shell (Bash). Sem ações de escrita por padrão.
set -euo pipefail
set +x
umask 077
cd "$(dirname "$0")"
rg="rg-streaming-hml"
net="vnet-streaming-hml"
modo=${1:-verificar}
falhar() { echo "$*" >&2; exit 1; }
case "$modo" in verificar|prever|instalar|alertas|testar) ;; *) falhar "Use verificar, prever, instalar, alertas ou testar." ;; esac
for cmd in az jq curl openssl; do command -v "$cmd" >/dev/null || falhar "Falta $cmd"; done
conta=$(az account show -o json)
sub=$(jq -er 'select(.state=="Enabled") | .id' <<<"$conta")
azcli() { az "$@" --subscription "$sub" --only-show-errors; }
echo "Assinatura ativa com final ${sub: -6}. Grupo $rg. Região Brazil South."
azcli group show -n "$rg" --query name -o tsv
vnet=$(azcli network vnet show -g "$rg" -n "$net" -o json)
jq -e '
  def tem($nome; $faixa; $servico):
    any(.subnets[]; .name==$nome and
      (.addressPrefix==$faixa or any(.addressPrefixes[]?; .==$faixa)) and
      any(.delegations[]?; (.serviceName|ascii_downcase)==($servico|ascii_downcase)));
  .location=="brazilsouth" and
  tem("snet-apps";"10.40.0.0/23";"Microsoft.App/environments") and
  tem("snet-mysql";"10.40.2.0/24";"Microsoft.DBforMySQL/flexibleServers")
' <<<"$vnet" >/dev/null || falhar "Rede diferente da prevista. Revise região, prefixos e delegações. Nada foi alterado."
echo 'Rede e delegações conferidas.'
inventario=$(azcli resource list -g "$rg" --query '[].{tipo:type,nome:name}' -o json)
jq -r '.[] | [.tipo,.nome] | @tsv' <<<"$inventario"
if [[ $modo == verificar ]]; then
  azcli mysql flexible-server list-skus --location brazilsouth -o table
  exit
fi
if [[ $modo == testar ]]; then
  api=$(azcli containerapp show -g "$rg" -n ca-streaming-api-hml -o json)
  fqdn=$(jq -er '.properties.configuration.ingress | select(.external==true and .allowInsecure!=true) | .fqdn' <<<"$api")
  [[ $fqdn == *.azurecontainerapps.io ]] || falhar "Origem de teste inesperada."
  azcli containerapp show -g "$rg" -n ca-streaming-admin-hml -o json | jq -e '.properties.configuration.ingress.external==false' >/dev/null
  codigo=$(curl --max-time 60 --retry 2 -sS -o /dev/null -w '%{http_code}' "https://$fqdn/")
  [[ $codigo == 200 ]] || falhar "Página de teste retornou HTTP $codigo."
  echo "HTTPS 200 em https://$fqdn/ e painel interno."
  banco=$(jq -er '[.[] | select((.tipo|ascii_downcase)=="microsoft.dbformysql/flexibleservers")] | select(length==1) | .[0].nome' <<<"$inventario")
  azcli mysql flexible-server show -g "$rg" -n "$banco" -o json |
    jq -e '.state=="Ready" and (.network.delegatedSubnetResourceId|endswith("/subnets/snet-mysql")) and .network.publicNetworkAccess!="Enabled"' >/dev/null
  azcli mysql flexible-server db show -g "$rg" --server-name "$banco" --database-name streaming_app --query name -o tsv
  echo 'Verificação de recursos concluída. Login SQL, restauração, SMTP, site e APK dependem de testes separados.'
  exit
fi
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
confirmar() {
  local resposta
  read -r -p "Para confirmar $modo em $rg, digite $modo e os seis caracteres finais da assinatura separados por espaço: " resposta
  [[ "$resposta" == "$modo ${sub: -6}" ]] || falhar "Cancelado."
}
if [[ $modo == alertas ]]; then
  # A lista de orçamentos pode conter endereços pessoais. Não a imprima.
  endpoint="https://management.azure.com/subscriptions/$sub/resourceGroups/$rg/providers/Microsoft.Consumption/budgets?api-version=2023-05-01"
  azcli rest --method get --url "$endpoint" -o json | jq -e '(.value|type)=="array" and (.value|length)==0 and (.nextLink==null)' >/dev/null || falhar 'Verifique os orçamentos já existentes e o acesso.'
  read -r -p 'Valor inteiro mensal na moeda de cobrança do grupo: ' limite
  [[ $limite =~ ^[1-9][0-9]*$ ]] || falhar "Valor inválido."
  read -r -p 'E-mail de alertas do titular: ' email
  [[ $email == ?*@?*.?* ]] || falhar "E-mail inválido."
  printf '%s' "$email" | jq -Rs --argjson valor "$limite" '{destinatario:{value:.},limite:{value:$valor}}' > "$tmp/config.json"
  echo 'Alertas em 50%, 75%, 90% e 100%. Sem desligamento automático.'
  confirmar
  azcli deployment group create -g "$rg" -n streaming-alertas -f alertas.bicep --parameters "@$tmp/config.json" -o none
  exit
fi
# A base é de instalação única. Evite sobrescrever infraestrutura parcial ou rotacionar senhas.
jq -e 'all(.[]; (.tipo|ascii_downcase) as $t | ($t|startswith("microsoft.network/")) or ($t|startswith("microsoft.consumption/")) or ($t|startswith("microsoft.insights/actiongroups"))) and all(.[]; (.tipo|ascii_downcase)!="microsoft.network/privatednszones")' <<<"$inventario" >/dev/null || falhar 'Há outros recursos no grupo. Confira a implantação anterior antes de continuar.'
jq -e 'all(.subnets[] | select(.name=="snet-apps" or .name=="snet-mysql"); ((.ipConfigurations//[])|length)==0 and ((.serviceAssociationLinks//[])|length)==0)' <<<"$vnet" >/dev/null || falhar 'Uma sub-rede já está ocupada.'
openssl rand -hex 24 | jq -Rs '{senhaAdmin:{value:("Az9!"+rtrimstr("\n"))}}' > "$tmp/config.json"
args=(-g "$rg" -n streaming-inicial -f servicos.bicep --parameters "@$tmp/config.json" --mode Incremental)
azcli deployment group what-if "${args[@]}" --no-pretty-print --result-format ResourceIdOnly -o json > "$tmp/plano.json"
jq -r '.changes[] | [.changeType, .resourceId] | @tsv' "$tmp/plano.json"
jq -e '(.changes|length)>0 and any(.changes[]; .changeType=="Create") and all(.changes[]; .changeType=="Create" or .changeType=="Ignore")' "$tmp/plano.json" >/dev/null || falhar 'Plano ambíguo ou com alterações em recursos existentes. Operação interrompida.'
[[ $modo == instalar ]] || exit 0
echo 'ATENÇÃO: cria serviços com custo recorrente, além de uma página pública HTTPS de teste.'
confirmar
azcli deployment group create "${args[@]}" --query properties.outputs -o json
bash ./hml.sh testar
