# Laboratório local opcional no Windows

O MySQL Server guarda os dados e responde às consultas. O Workbench é o programa que mostra esses dados na tela. Se você só instalou o Workbench, ainda precisa do servidor. Este guia serve para treinar no próprio PC, mesmo com o Azure desligado.

Antes de começar, entenda três nomes. A **porta** é o número usado para chegar a um serviço. O **firewall** controla quais conexões podem entrar. O **TLS** protege os dados durante a conexão. Vamos manter o banco acessível só neste computador.

## O que instalar

Instale o [MySQL Community Server 8.4 LTS](https://dev.mysql.com/downloads/mysql/8.4.html) no Windows de 64 bits com o cliente de linha de comando. Use dados fictícios. A conta de desenvolvimento poderá alterar tabelas locais. Use uma conta diferente nos testes do Azure.

## 1. Restringir o serviço ao PC

1. No [Configurator](https://dev.mysql.com/doc/refman/8.4/en/mysql-configurator-workflow-server.html), use TCP 3306, desmarque a opção de abrir o Firewall do Windows, proteja a conta administrativa e habilite início automático do serviço. Não configure encaminhamento de porta no roteador.
2. Localize o arquivo de opções efetivamente usado pelo serviço nas propriedades de `services.msc`. Faça uma cópia privada. Na seção `[mysqld]`, ajuste as entradas existentes ou adicione as ausentes e reinicie o serviço.

```ini
bind-address=127.0.0.1
mysqlx-bind-address=127.0.0.1
```

3. Confira as portas personalizadas separadamente caso existam. O script considera a porta SQL escolhida e a porta X padrão 33060. Confira também regras antigas de firewall. Não publique a saída do terminal.

## 2. Preparar e testar

Na raiz do projeto, em PowerShell 5.1 ou posterior, revise o [script](Streaming-Windows.ps1). Execute cada ação separadamente e pare no primeiro erro.

```powershell
.\infra\windows\Streaming-Windows.ps1 -Acao Conferir
.\infra\windows\Streaming-Windows.ps1 -Acao Preparar
.\infra\windows\Streaming-Windows.ps1 -Acao Testar
```

- **Conferir** verifica a escuta local e o serviço Windows. Se o banco aceitar conexões de outros computadores, corrija a configuração antes de continuar.
- **Preparar** só para uma base nova. O cliente pede a senha administrativa após a confirmação `CRIAR`. A senha aleatória gerada para `streaming_dev` aparece no terminal. Não grave a sessão, não compartilhe a tela e guarde a senha em um gerenciador privado. Uma falha no meio do processo pode deixar só parte dos itens criada. Em caso de erro, confira base, conta e concessões no Workbench. Não apague dados para repetir a operação.
- **Testar** usa `streaming_dev` em `127.0.0.1:3306` com TLS obrigatório. Espere teste 1, base `streaming_app`, conta local e `Ssl_cipher` preenchido. O Flyway é a ferramenta que registra as mudanças nas tabelas. Antes da primeira execução, o histórico pode estar ausente. Repita após reiniciar o serviço. No Workbench, use Standard TCP/IP com os mesmos dados e SSL obrigatório.

## 3. Spring local e recuperação

Use o [guia de ambiente](../../docs/ambiente/EXECUCAO_LOCAL.md) para JDK 17, Maven e Mailpit. Não inicie o contêiner do banco em paralelo para este teste. Depois de revisar as mudanças nas tabelas e a base de desenvolvimento disponível, rode na raiz do repositório.

```powershell
.\infra\windows\Streaming-Windows.ps1 -Acao Iniciar
```

Após confirmar `INICIAR`, o programa prepara as configurações, executa os testes e, se tudo der certo, inicia o Java no PC. Verifique o retorno HTTP 200 e `UP` em `http://127.0.0.1:8080/actuator/health` e confira `SELECT version, success FROM flyway_schema_history` no Workbench. Preserve a V1. O estado de saúde pode incluir o e-mail de teste.

J3 prepara uma cópia por **Server → Data Export** do Workbench com conta autorizada, fora do repositório. Proteja a cópia e mantenha outra em destino separado do PC. J1 e M1 validam via **Data Import** em outra instância isolada. Confira o destino e os comandos de seleção de base antes de importar. Compare contagens, chaves, histórico Flyway e uma faixa fictícia. Cronometre a recuperação e registre a data da última cópia válida. Definam com o titular frequência, retenção e responsável pelo ensaio. O backup de mídias exige verificação separada.

O banco deste guia atende apenas o PC. A [homologação no Azure](../azure/README.md) usa outra instância na VM Linux.
