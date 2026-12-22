# Como ensaiar a recuperação sem tocar no servidor da equipe

Uma cópia só ajuda se a equipe conseguir usá-la para recuperar o que perdeu. Na [tarefa #48](https://github.com/KusKusDosKlan/streaming_de_musica/issues/48), separe o teste local da comprovação no Azure. Anote os resultados separadamente.

## 1. Testar os arquivos sem conta ou internet

Na raiz do projeto, use Python 3.11 ou mais recente e rode `python3 infra/azure/test_recuperacao.py`. Os testes geram um segundo de som e uma amostra de comandos de banco. Conferem os arquivos recuperados e recusam problemas como áudio cortado e destino já existente. A consulta ao banco é simulada.

Se o áudio de teste estiver vazio ou cortado, o ensaio para antes de criar a pasta de destino. Isso vale mesmo se o arquivo já estava danificado quando foi feito o registro de integridade. Corrija a amostra e repita o teste. Se a pasta já existir, preserve os arquivos e escolha uma pasta nova. O ensaio também confere o áudio depois de copiá-lo.

## 2. Ensaiar com MySQL 8.4 em um computador local

Use uma máquina de testes com Podman ou Docker **local**, sem ligação com servidor remoto. Um contêiner é um ambiente separado para executar um programa. O ensaio cria um contêiner por vez, sem acesso à rede e sem compartilhar pastas com o computador. Separe memória livre para o MySQL e até 1 GB de dados temporários.

Se faltar a imagem, o pacote que contém o MySQL, obtenha a oficial com `podman pull docker.io/library/mysql:8.4`. Essa preparação usa internet. Registre a identificação da imagem usada. Se usar Docker, troque `podman` por `docker` nos dois comandos.

```bash
python3 infra/azure/ensaio_recuperacao.py podman
```

1. O programa cria um banco vazio, aplica o arquivo V1 do projeto sem alterá-lo e insere uma conta fictícia, artista, álbum, faixa e lista. O acesso local sem senha existe apenas dentro do contêiner descartável, com a rede desligada.
2. Exporta as tabelas, gera o áudio de teste e calcula o SHA-256, um resumo do conteúdo para comparar os arquivos antes e depois. Remove a primeira instância.
3. Em outra pasta, confere os arquivos e lê o áudio. Importa o banco em uma segunda instância vazia e verifica se a lista pertence à conta certa e se aponta para a faixa recuperada.
4. Ao final, remove a segunda instância e os arquivos temporários. O tempo exibido vai da recuperação dos arquivos até a remoção da segunda instância. Em caso de interrupção, confira os contêineres restantes antes de repetir. Nunca remova recursos da equipe para limpar este teste.

Se o processo falhar, registre a etapa e interrompa o ensaio. Esse teste prepara a equipe para o próximo passo. Ele não guarda cópias permanentes, não usa dados da VM e não testa o reprodutor do aplicativo.

## 3. Proposta para validar com o titular e os seis integrantes

- **Responsáveis sugeridos** — J1 acompanha as cópias e atende falhas no ensaio e na apresentação. J4 assume se J1 estiver indisponível e confere a versão publicada. J3 valida os dados e M1 repete a reprodução em outro aparelho. Confirmar os nomes e o substituto na Issue.
- **Quando copiar** — Antes de cada mudança de versão e ao fim de cada dia com gravações, antes de desligar o banco. Pausar alterações durante a cópia coordenada. Exportar o MySQL e copiar as mídias privadas com uma lista que relacione cada faixa à versão e ao resumo do arquivo. Manter uma cópia protegida fora da VM e separada da origem, com acesso restrito. Proposta de retenção de sete dias e uma cópia validada do ensaio até a apresentação. Confirmar espaço, custo, prazo e autorização antes de ativar. Não apagar a última cópia validada.
- **Como acompanhar** — Registrar início, fim, versão, quantidade de arquivos e resultado em local restrito. Se a cópia falhar, faltar uma faixa ou o resultado diário não chegar, avisar o plantonista e registrar o incidente sem dados pessoais. Preservar a cópia anterior e repetir a verificação antes de publicar.
- **Como recuperar** — Em destino isolado e autorizado, conferir os resumos antes de importar. Usar a cópia de homologação com dados fictícios, conferir contagens e referências, fazer login, abrir uma lista e tocar a faixa do início e do meio. Cronometrar até o primeiro uso bem-sucedido e confirmar que o ambiente original permaneceu intacto.
- **Como voltar de versão** — No ensaio isolado, anotar a versão em uso e confirmar se a anterior funciona com as tabelas atuais. Se for compatível, voltar à versão anterior, validar login, lista e áudio, medir o tempo e retornar à versão prevista. Se houver incompatibilidade, interromper a mudança e avaliar a recuperação em separado. Não importar uma cópia por cima do banco ativo.
- **Reserva local** — Preparar uma cópia protegida com dados fictícios e músicas autorizadas. Testá-la sem internet antes da apresentação. A equipe ainda precisa demonstrar o Azure funcionando.

Registre na Issue a data e o horário de Brasília, a versão do código (SHA), a PR, o ambiente, a duração, o total conferido, a falha simulada, o resultado da volta e quem revisou. Não envie cópias, senhas, links privados ou registros brutos ao GitHub.
