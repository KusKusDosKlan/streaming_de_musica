#!/usr/bin/env bash
# Exercita o fluxo sem assinatura, credenciais, chamadas externas ou recursos reais.
set -euo pipefail
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf -- "$tmp"' EXIT
export PATH="$tmp:$PATH" LOG="$tmp/chamadas"
cat > "$tmp/az" <<'AZ'
#!/usr/bin/env bash
set -eu
echo "$*" >> "$LOG"
case "$*" in
  "account show "*) echo '{"state":"Enabled","id":"simulada-123456"}' ;;
  "group show "*) echo rg-streaming-hml ;;
  "network vnet show "*)
    jq -n --arg region "$REGIAO" --arg servico "$SERVICO" '{
      location:$region, subnets:[{name:"snet-apps",addressPrefix:"10.40.0.0/23",delegations:[{serviceName:$servico}]}]
    }' ;;
  "resource list "*) echo "$RECURSOS" ;;
  "containerapp show "*)
    externo=true
    if [[ $* == *ca-streaming-admin-hml* ]]; then externo=$PAINEL; fi
    jq -n --argjson aberto "$externo" --argjson inseguro "$HTTP" '{
      properties:{configuration:{ingress:{external:$aberto,allowInsecure:$inseguro,fqdn:"exemplo.azurecontainerapps.io"}}}
    }' ;;
  "deployment group what-if "*) echo "$PLANO" ;;
  "deployment group create "*) echo '{}' ;;
  *) exit 88 ;;
esac
AZ
cat > "$tmp/curl" <<'CURL'
#!/usr/bin/env bash
[[ ${!#} == https://exemplo.azurecontainerapps.io/ ]] || exit 88
echo "$STATUS"
CURL
chmod +x "$tmp/az" "$tmp/curl"
export REGIAO=brazilsouth SERVICO=Microsoft.App/environments RECURSOS='[]'
export PAINEL=false HTTP=false STATUS=200 PLANO=''
plano() {
  jq -cn --arg tipo "$1" --arg id "/subscriptions/simulada/resourceGroups/rg-streaming-hml/providers/$2" \
    '{changes:[{changeType:$tipo,resourceId:$id}]}'
}
PLANO=$(plano Create Microsoft.App/managedEnvironments/exemplo)
n=0
caso() {
  local rc=0
  : > "$LOG"
  bash ./hml.sh "$2" <<< "${3:-}" >"$tmp/saida" 2>&1 || rc=$?
  if [[ ($1 == ok && $rc != 0) || ($1 == erro && $rc == 0) ]]; then
    cat "$tmp/saida" >&2
    echo "Falha no cenário $((n+1)): $2" >&2
    exit 1
  fi
  if grep -Eq '^mysql |^relay |senhaAdmin|--parameters' "$LOG"; then exit 1; fi
  if [[ $2 == instalar && $1 == ok ]]; then
    [[ $(grep -c '^deployment group create ' "$LOG") == 1 ]]
  else
    ! grep -q '^deployment group create ' "$LOG" || exit 1
  fi
  n=$((n+1))
}
caso ok verificar
caso ok testar
grep -q 'não foram testados' "$tmp/saida"
PAINEL=true caso erro testar
HTTP=true caso erro testar
STATUS=503 caso erro testar
REGIAO=outra caso erro verificar
SERVICO=outro caso erro verificar
RECURSOS='[{"tipo":"Microsoft.KeyVault/vaults","nome":"existente"}]' caso erro instalar 'instalar 123456'
caso ok prever
caso erro instalar 'instalar 000000'
for tipo in Modify Delete Ignore; do
  PLANO=$(plano "$tipo" Microsoft.App/managedEnvironments/exemplo) caso erro instalar 'instalar 123456'
done
for id in Microsoft.DBforMySQL/flexibleServers/db Microsoft.Relay/namespaces/relay Microsoft.Network/privateDnsZones/dns Microsoft.KeyVault/vaults/kv/secrets/db; do
  PLANO=$(plano Create "$id") caso erro instalar 'instalar 123456'
done
PLANO='{"changes":[]}' caso erro prever
caso ok instalar 'instalar 123456'
if grep -Eqi 'DBforMySQL|Microsoft[.]Relay|privateDnsZones|senhaAdmin|hostMysql|snet-mysql|vaults/secrets' servicos.bicep; then
  echo 'Dependência inesperada no modelo de nuvem.' >&2
  exit 1
fi
echo "$n cenários simulados passaram e o modelo passou na inspeção de dependências."
