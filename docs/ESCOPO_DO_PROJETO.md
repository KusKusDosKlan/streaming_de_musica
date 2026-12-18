# O que vamos entregar

A primeira etapa é fazer a mesma conta e o mesmo catálogo funcionarem no celular, no site e no painel. Na apresentação de **3 de fevereiro de 2027**, a meta é mostrar o sistema completo no Azure, inclusive a reprodução de áudio.

## O que precisa estar pronto em cada data

Os prazos abaixo são metas de conclusão. A equipe pode começar os preparativos antes. Use as [tarefas no GitHub](https://github.com/KusKusDosKlan/streaming_de_musica/issues) para conferir o que já passou nos testes.

| Versão e prazo em 2027 | Como demonstrar que funciona | Tarefas |
| --- | --- | --- |
| v0.1.0 · 08/01 | Criar uma conta, confirmar o e-mail, entrar, renovar o acesso, sair e recuperar a senha. Consultar títulos e artistas pelo site e Android. Conferir permissões e o acesso inicial do painel. O teste é local e ainda não exige áudio. | #6 a #21 |
| v0.2.0 · 11/01 | Tocar uma faixa pelo site e Android, avançar na música e conferir o histórico de reprodução. | #29 a #31 e #33 |
| v0.3.0 · 14/01 | Administrar artistas e álbuns, enviar áudio e capa, publicar uma faixa e consultar relatórios. | #32 e #34 a #36 |
| v0.4.0 · 16/01 | Baixar uma música, ouvir em modo avião, voltar à internet, sincronizar o histórico e remover a cópia. | #37 a #40 |
| v0.5.0 · 19/01 | Buscar músicas, montar listas, conversar, simular um pagamento e ouvir em grupo. Na sessão chamada Jam, o anfitrião controla a fila e os demais acompanham. | #41 a #45 |
| v0.6.0 · 20/01 | Testar o sistema no [Azure](GITHUB-VS-SERVIDOR.md) por outra rede, com conexões protegidas. Recuperar uma cópia do banco em ambiente separado. | #46 a #49 |
| v1.0.0 · 02/02 | Desde 21/01, repetir testes e corrigir erros. Até 30/01 separar a versão que pode ir à apresentação. Ensaiar, conferir o arquivo de instalação do Android e deixar tudo pronto na véspera. | #50 a #54 |

## O que mostrar com duas contas

São testes planejados. Para falar em tempo real, o site e o aplicativo mantêm uma conexão aberta com o servidor. Essa conexão se chama **WebSocket**. Quando é protegida por criptografia, usamos a sigla **WSS**.

1. **Conversa (#43).** Pelo site, envie uma mensagem, uma faixa e uma lista de músicas para a segunda conta no Android. Desligue a internet por alguns segundos. Ao voltar, confira se a mensagem aparece só uma vez e se uma pessoa de fora não consegue ler a conversa.
2. **Pagamento de teste (#44).** Exiba “Simulação” em todas as telas. Teste aprovação, recusa e cancelamento. Repita o mesmo pedido e confira que só existe um registro para ele. O teste não deve mudar as permissões do usuário.
3. **Jam (#45).** Uma pessoa cria a sessão e convida a outra. Quando quem criou a sessão pausar a música, os dois aparelhos devem acompanhar. Pela conexão contínua passam a fila, a posição e os comandos. Cada aparelho busca diretamente do servidor os trechos de áudio que precisa, recurso chamado **HTTP Range**. Confira se os aparelhos voltam à mesma posição após uma queda de rede e se a sessão termina quando o anfitrião sai.

## O que está fora do projeto escolar

- O pagamento da #44 é uma **simulação local**. Ninguém paga de verdade. Usem dados fictícios, sem cartão real ou assinatura comercial.
- O usuário comum tem o papel `USER` e o administrador, `ADMIN`. A equipe não precisa de um plano `PREMIUM`.
- Usem músicas próprias ou autorizadas. As cópias no aparelho ficam em área privada, sem licença de sete dias ou mecanismo comercial de bloqueio de reprodução.
- A equipe precisa combinar os campos que os programas trocam e testá-los. O projeto não exige uma ferramenta específica como Spring Cloud Contract.

## Por que o acesso à conta expira?

Ao entrar, o programa recebe um comprovante temporário de acesso, chamado **token**. Ele serve para identificar a conta. A validade desse comprovante é independente do prazo de uso de uma música baixada. Os links para recuperar a senha também têm prazo próprio. Veja as [regras de acesso](api/DECISOES_DA_EQUIPE.md).

## Para quem vai alterar o banco

A primeira instrução de criação das tabelas, chamada V1, ainda contém `PREMIUM` e exige uma data em `downloads.license_valid_until`. Antes de remover qualquer valor, confira o que depende dele. Na #37, crie uma nova atualização do banco, chamada **migração**, para retirar a exigência de uma data de licença. Preserve `V1__create_tables.sql` e os dados existentes. O aplicativo deve informar falhas ao baixar e permitir remover a cópia.

Se faltar tempo, registrem na tarefa o que ficou pendente e combinem qualquer mudança de escopo antes de alterar os critérios de conclusão. Um teste em apenas um aparelho não comprova que todos os canais funcionam.
