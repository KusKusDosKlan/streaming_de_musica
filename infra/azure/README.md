# Homologação híbrida em Brazil South

[Arquitetura](../../docs/GITHUB-VS-SERVIDOR.md) · [MySQL no Windows](../windows/README.md) · [Custos](CUSTOS.md) · [Planejamento #46](https://github.com/KusKusDosKlan/streaming_de_musica/issues/46)

O MySQL 8.4 ficará no PC dedicado. A criação do Flexible Server foi recusada em Brazil South (`ProvisionNotSupportedForRegion`). Por enquanto há dois testes independentes. O Azure serve imagens de demonstração e o Spring pode ser testado no próprio PC após a instalação do MySQL Server. **Não há conexão entre a nuvem e esse banco.**

## Ambiente já existente

Na raiz do projeto, use o Bash do Azure Cloud Shell com a assinatura correta. Não compartilhe a saída bruta. Para o grupo atual, use apenas as consultas abaixo.

```bash
bash infra/azure/hml.sh verificar
bash infra/azure/hml.sh testar
```

- `verificar` lê o inventário e confere a região e a delegação de `snet-apps`. A sub-rede antiga `snet-mysql` pode continuar no lugar.
- `testar` exige a página externa em HTTPS com resposta 200 e a configuração de ingresso interno do painel sem HTTP inseguro. Não testa o conteúdo da aplicação, o acesso de um administrador, SQL, restauração ou a ponte.
- Se houve provisionamento parcial, confira o histórico de implantações, o inventário, o cofre e os custos com o titular. A retirada dos recursos do modelo não apaga DNS, segredos ou outros objetos que já existam. Não reutilize a senha administrativa antiga no PC. Não repita a instalação nem apague o grupo.

## O que o modelo cria em uma primeira instalação

- Ambiente Container Apps em Consumption na VNet existente, com uma página externa e um painel interno de teste. Ambos usam a imagem de demonstração da Microsoft com digest fixo, zero a uma réplica e identidade gerenciada sem concessões automáticas.
- Blob Storage LRS com HTTPS, acesso anônimo e chave compartilhada desativados, contêineres `audio` e `capas`, versões e retenção de exclusões por sete dias. O endpoint público exige autorização.
- Registro Basic sem administrador, Key Vault com RBAC e Log Analytics com retenção de 30 dias. A meta de 0,1 GB por dia para logs de sistema pode ser excedida antes do corte.

O Bicep não provisiona servidor de banco, DNS do MySQL, usuário, senha SQL, Relay ou VM. O script não instala programas no Windows. Não há deploy automático.

## Validação antes de uma instalação nova

1. Fora do Azure, em Bash com jq, rode `bash infra/azure/test-hml.sh`. O teste simula Azure CLI e curl. Compile cada modelo com `az bicep build --file infra/azure/servicos.bicep --stdout > /dev/null` e repita com `alertas.bicep`. Confira também com ShellCheck.
2. Somente numa instalação nova, valide permissões, saldo, custos e a VNet `vnet-streaming-hml` com `snet-apps` livre em `10.40.0.0/23` e delegada a `Microsoft.App/environments`. A ação `bash infra/azure/hml.sh prever` usa modo incremental e recusa modificações, exclusões e planos sem criações.
3. Revise cada criação com o titular. Somente com autorização de custo e exposição da página, `bash infra/azure/hml.sh instalar` repete a prévia, solicita confirmação e cria os recursos. Se falhar, interrompa e confira o inventário. A ação opcional `alertas` cria um orçamento do grupo, separado do orçamento da assinatura. Não duplique alertas existentes.

## Antes da demonstração integrada

| Etapa | Evidência exigida |
| --- | --- |
| #47 · Aplicações | Imagens revisadas, permissões mínimas, API com acesso ao banco por ponte aprovada, Flyway validado, SMTP de teste, login, Blob privado, HTTP Range e WSS. PHP só consome a API. |
| #48 · Recuperação | Cópia protegida fora do PC, restauração isolada, integridade das referências às mídias e tempo de recuperação medido. |
| #49 · Acesso externo | Login e catálogo com APK via dados móveis e web em outra rede. Interromper e recuperar a ponte em teste controlado, verificar novas consultas sem duplicar operações. |

Registre data, revisão, SHA, ambiente, responsável e resultado sem credenciais. O aceite da v0.6.0 exige o sistema integrado no Azure até 20/01/2027. A página de teste e o MySQL local isolado não atendem a esse critério.
