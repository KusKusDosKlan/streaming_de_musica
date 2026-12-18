# Como o celular, o site e o painel usam o Java

Quando alguém abre o catálogo pelo celular, o aplicativo pede uma página de músicas ao Java. O Java verifica se a pessoa pode ver a lista, consulta o banco MySQL e devolve a resposta. O conjunto de operações que o Java oferece aos outros programas é a **API**.

O painel PHP usa a mesma API. O site é montado pelo próprio Java com Thymeleaf e pode chamar as mesmas regras diretamente. A senha do banco fica fora do aplicativo e do painel.

## Como ler um pedido

Em `GET /api/v1/tracks/1`, a palavra `GET` significa consultar. `/api/v1` indica a versão da API, `tracks` representa as faixas e `1` identifica a faixa desejada. Chamamos o caminho de **rota**. A ação e a rota juntas identificam uma operação.

O programa recebe um código de resultado. Por exemplo, `200` indica sucesso, `401` pede identificação válida e `403` indica falta de permissão. Os dados podem chegar organizados em campos, como título e artista. Esse formato se chama **JSON**.

## Onde conferir os detalhes

- [Pedidos e respostas da v0.1.0](COMUNICACAO_API_v0.1.0.md) mostra quais campos enviar e o que esperar em cada caso.
- [Regras da equipe](DECISOES_DA_EQUIPE.md) explica quem pode fazer cada operação e por quanto tempo um acesso vale.
- [Escopo](../ESCOPO_DO_PROJETO.md) separa contas e catálogo das etapas de reprodução e publicação.
- [Revisão no GitHub](../FLUXO-DE-EQUIPE.md) explica como propor uma mudança.

A tarefa #6 definiu o comportamento esperado. Só os testes da tarefa correspondente confirmam o que já funciona.

## Quando um campo mudar

Atualize o exemplo principal e a regra correspondente. Avise na proposta de alteração quais telas usam aquele campo, o que deixa de funcionar e em que ordem as partes precisam ser atualizadas. Ajuste os testes e peça a quem trabalha nas telas afetadas que confira a mudança. Registre a decisão antes de usar uma proposta como regra.
