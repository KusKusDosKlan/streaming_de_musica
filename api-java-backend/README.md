# Streaming · Java, MySQL e Thymeleaf

Esta branch traz a base Java da v0.1.0 e uma demonstração da experiência web. O mesmo Spring Boot atende as páginas com sessão e os clientes REST com JWT. O painel PHP e o Android usam a API. Nenhum cliente precisa da senha do MySQL.

## Testar no Windows com IntelliJ

Você precisa de **JDK 17**, **IntelliJ IDEA** e **Docker Desktop** rodando em modo de contêineres Linux com Compose v2. A primeira execução baixa as imagens e as dependências do Maven. O Workbench é opcional.

1. Abra a pasta **api-java-backend** em File → Open. Importe o pom.xml como Maven e escolha o JDK 17 em Project Structure. Aguarde a sincronização.
2. No terminal dessa pasta, rode `docker compose up -d --wait`. O Docker inicia o MySQL 8.4 e o Mailpit. Eles só escutam na máquina local. O banco usa a porta 3310 para não disputar a 3306 de outra instalação.
3. Na barra superior escolha **Vinil local** e clique em Run. A configuração está em [.run/Vinil.run.xml](.run/Vinil.run.xml). Se ela não aparecer, execute a classe `com.IEGP3.streamingApp.StreamingAppApplication` no módulo `streaming-app` com **Program arguments** `--spring.profiles.active=demo`. Com Maven instalado, outra opção é `mvn spring-boot:run "-Dspring-boot.run.profiles=demo"`.
4. Confira [a saúde do servidor](http://localhost:8080/actuator/health). Espere o estado UP. Abra [a tela inicial](http://localhost:8080/). A introdução aparece uma vez por aba, pode ser pulada e respeita a preferência por movimento reduzido.
5. Clique em **Criar conta**. Use um endereço fictício, como `lua@example.test`, um usuário como `lua.som` e uma senha de teste. Abra o [Mailpit](http://localhost:8025/), copie os seis dígitos recebidos e confirme na mesma janela do cadastro. Depois faça login. Nenhum e-mail de demonstração precisa sair do PC.
6. Para encerrar, pare a aplicação no IntelliJ e rode `docker compose stop`. O volume mantém o banco. Para voltar, repita os passos 2 e 3.

**Se houver erro**, confira `docker compose ps`, as portas 3310, 1025, 8025 e 8080 e se o perfil ativo é demo. Não misture demo com prod. Não use contas ou senhas reais. A configuração demo usa um esquema exclusivo, sem depender do banco definido em DB_URL. Se precisar de outro MySQL, use um esquema vazio exclusivo e as variáveis VINIL_DEMO_DB_URL, VINIL_DEMO_DB_USERNAME e VINIL_DEMO_DB_PASSWORD. Use um usuário com permissões apenas nesse esquema. Mantenha o Mailpit local. Se trocar SERVER_PORT, ajuste APP_PUBLIC_BASE_URL junto.

## Código por e-mail na web

O cadastro e a recuperação usam um código com validade de dez minutos. Cinco erros o invalidam. Após um minuto, clique em **Reenviar código** para substituí-lo. Use a mesma aba e o e-mail mais recente. Para retomar o cadastro após perder a sessão, repita os dados e a senha original. A conta pendente conserva seus dados.

Na recuperação, a página responde da mesma forma para um endereço desconhecido. A mudança de senha exige confirmação e encerra as sessões anteriores. O controle de envio por destinatário e IP é local ao processo. Antes de usar mais de uma instância na nuvem, centralize esse limite. O cadastro e a recuperação pela API REST preservam os links para compatibilidade. Os dois formatos de mensagem incluem texto simples e HTML com a imagem do disco incorporada.

## Explorar discos e ouvir

- Filtre por gênero ou busque por artista, álbum ou faixa. **Ver todos** expande as dez fichas de lançamentos. Cada ficha informa artista, gênero, autoria da capa, licença e fonte. As capas foram redimensionadas para WebP. Os dados ficam em `src/main/resources/static/js/app.js` e os arquivos, em `static/art/capas`.
- As fichas são editoriais. Os áudios comerciais não acompanham o projeto. **Para ouvir agora** usa as faixas do banco. No perfil demo, as três prévias instrumentais autorais têm 22 segundos cada. A vitrola usa o selo da capa local cadastrada, a arte da prévia ou o símbolo padrão para mídia sem capa.
- Para testar a **Jam**, abra duas contas em navegadores separados. Na aba Jam, adicione um contato, escolha a conversa e convide. A segunda pessoa abre a mesma conversa, entra na Jam e adiciona uma faixa à fila. Quem iniciou controla pausa, avanço e encerramento.

### Experimentar o player

1. Em **Para ouvir agora**, abra uma das três prévias do perfil demo. Alterne entre **Vinil**, **Letra** e **Videoclipe**. Os versos ilustram a sincronização em uma faixa instrumental. Toque em um verso para avançar até ele. Na Jam, só o anfitrião controla a posição.
2. Pause e retome o clipe. O áudio da faixa controla a posição do vídeo, que fica sem som próprio. Ao trocar de aba, o vídeo para e o áudio continua.
3. Clique no ícone de janela em **Miniplayer**. Em um navegador compatível com Document Picture-in-Picture, arraste a janela pela barra de título e mude para outro aplicativo. Troque de faixa e use as setas no canto da capa para expandir a vitrola. O áudio deve continuar da mesma posição.
4. Use **Testar capa** para escolher uma imagem de até 16 MB. A marca, o fundo e os controles usam as cores lidas da imagem. Sem pixels legíveis, o tema fica neutro. **Adicionar letra** aceita LRC ou TXT em UTF-8 de até 500 KB. **Adicionar clipe** aceita vídeo compatível com o navegador. Essas escolhas ficam no navegador até mudar de faixa ou recarregar.

### Testar a janela flutuante

- Use o Chrome atualizado no computador, em `localhost` ou HTTPS. Mantenha a aba do streaming aberta. Fechar ou recarregar a página encerra a reprodução.
- Pause em um ponto conhecido, abra a janela e confira a posição. Retome, ajuste o volume e troque de faixa. A capa, o título e as cores devem acompanhar a música. Pressione Escape ou clique no ícone de expansão para voltar à vitrola.
- Feche pelo X da janela. Confira se os controles do rodapé continuam disponíveis e abra o miniplayer novamente.
- Sem suporte à janela sempre visível, o site tenta abrir uma janela comum em computadores com mouse. Ela pode ficar atrás de outros aplicativos. Se a abertura for bloqueada ou indisponível, arraste a cápsula pela alça superior dentro da página.

### Disponibilizar uma faixa já cadastrada

Consulte o ID da faixa no MySQL. No diretório de trabalho do Java, crie `storage/audio/<id>/` ou use a raiz configurada em `STORAGE_AUDIO_DIR`. Para o ID 42, por exemplo, coloque o áudio em `storage/audio/42/audio.mp3`. Use apenas mídias autorizadas, fora da pasta pública e do Git. Atualize o catálogo depois de copiar os arquivos.

| Arquivo no servidor | Uso |
| --- | --- |
| `audio.mp3` | Reprodução da faixa |
| `capa.webp`, `capa.jpg`, `capa.png` ou `capa.avif` | Primeira capa disponível nessa ordem, com prioridade sobre a do álbum |
| `letra.lrc` | Um verso por linha, por exemplo `[00:08.50]Segundo verso` |
| `clipe.mp4` | Vídeo alinhado ao início do áudio |

A capa e os arquivos de letra e vídeo são opcionais. Para uma capa externa do álbum, configure `MEDIA_COVER_ORIGIN` com a origem HTTPS sem barra final. A URL da imagem deve pertencer a essa origem, sem parâmetros ou fragmentos. O serviço de imagens precisa liberar a leitura por CORS para a aplicação.

A web busca arquivos privados em `GET /social/faixas/{id}/midia/{tipo}` com sessão. Clientes com JWT usam `GET /api/v1/tracks/{id}/media/{tipo}` com `audio`, `cover`, `lyrics` ou `video`. Use o ID da faixa para montar a rota JWT. Áudio e vídeo aceitam `Range`. Um intervalo válido retorna 206, um intervalo fora do arquivo retorna 416 e mídia ausente retorna 404. A gravação pelo painel administrativo está prevista na [Issue #34](https://github.com/KusKusDosKlan/streaming_de_musica/issues/34).

## Busca, curtidas e playlists

1. No **Início**, passe o ponteiro ou use Tab para revelar o disco. Em tela de toque, toque uma vez para mostrar o vinil e novamente para ver os créditos.
2. Em **Buscar**, digite `baia` para encontrar **Baía azul**. O campo procura faixas de todas as páginas do banco. As dez fichas editoriais também aceitam pesquisa por gênero.
3. Marque o coração e abra **Biblioteca → Músicas curtidas**. Se já havia curtidas neste navegador, use **Importar curtidas deste navegador** na conta correspondente.
4. Escolha **Nova playlist**, defina nome, descrição, cor e capa. O botão **+** de cada faixa permite criar uma lista ou adicionar à existente. Use as setas para ordenar e × para remover. Recarregue a página para conferir.
5. **Reproduzir** segue a ordem salva e pula faixas sem áudio disponível. As músicas podem aparecer em várias playlists. Cada lista aceita até 250 faixas distintas.
6. **Enviar playlist** no chat compartilha os títulos como texto. A outra pessoa não ganha acesso à lista. Não há upload de capa pessoal. As opções são cor, artes das prévias e capas com créditos.

### Contrato de integração

A busca aceita `GET /api/v1/search?q=baia&page=0` com JWT ou `GET /social/busca?q=baia&page=0` com sessão. Retorna `items`, `page` e `more` em páginas de 20 itens, ordenadas por título e ID. O caminho físico do áudio é privado.

A biblioteca usa o prefixo `/api/v1/library` com JWT ou `/social/biblioteca` com sessão e CSRF nos envios. O servidor identifica o proprietário pela autenticação. As rotas abaixo são relativas ao prefixo.

| Método e rota | Dados e resultado |
| --- | --- |
| GET no prefixo | `lists` com resumo e revisão, e `likes` com faixas curtidas |
| POST /likes/{id} | `{"liked":true}` salva a faixa, `false` remove |
| POST /lists | `{"name":"Viagem","description":"","color":"#882542","art":null,"revision":0}` cria uma playlist e retorna o ID |
| GET /lists/{id} | Faixas na ordem gravada |
| POST /lists/{id} | Mesmos campos da criação com a revisão atual |
| POST /lists/{id}/tracks | `{"tracks":[3,1],"revision":0}` substitui a sequência usando IDs existentes |
| POST /lists/{id}/delete?revision=1 | Exclui a playlist após conferir a revisão |

A edição e a reordenação incrementam a revisão. Em caso de 409, recarregue antes de repetir. Uma lista de outra conta retorna 404. A integração com o aplicativo Android ainda precisa de validação própria.

## Roteiro de teste em dupla

| Ação | O que deve acontecer |
| --- | --- |
| Tente entrar antes de confirmar. Depois confirme pelo Mailpit. | O primeiro login é recusado e o segundo abre o catálogo. O código é de uso único e vale por dez minutos. |
| Escolha **Ouvir agora**, pause e retome. | O disco gira durante o áudio. Ao pausar, ele para no mesmo ângulo e a agulha se levanta. |
| Abra **Vitrola** e selecione um áudio próprio. | A reprodução fica no navegador, sem upload para o servidor. |
| Edite nome, biografia e foto em **Meu perfil**. | As alterações permanecem depois de recarregar. O ID e o nome de usuário continuam iguais. |
| Em janela privada, crie uma segunda conta confirmada. | Em **Conversas**, adicione a outra conta por ID numérico, #ID, @usuário ou nome exato sem ambiguidade. Clique no contato e envie uma mensagem. Para criar grupo, selecione dois ou mais contatos. |
| Envie uma faixa ou uma seleção. Convide para Jam com a conversa aberta nos dois navegadores. | Entre na segunda janela e adicione uma prévia à fila. O anfitrião pausa, retoma, avança ou encerra. Mantenha as abas abertas no teste. |
| Use **Esqueci a senha**. | Use o código do Mailpit na janela original e informe a nova senha em até cinco minutos. As sessões anteriores expiram no próximo acesso. |

## O que é demonstração

- A aplicação cria o esquema com Flyway. A V1 foi preservada. A V2 invalida links antigos e adiciona os dados de conta e renovação. A V3 guarda contatos, grupos e mensagens. A V4 adiciona o hash dos códigos e o contador de erros. A V5 registra a personalização das playlists e as curtidas. O perfil demo adiciona três prévias originais de 22 segundos em catálogo vazio. Não aponte esse perfil para uma base compartilhada.
- A interface usa a arte, a tipografia e os ícones do protótipo Streaming-Social. As seleções da casa reorganizam as faixas da página. Playlists pessoais e curtidas são salvas no MySQL por conta. O chat persiste no MySQL, exibe as últimas 80 mensagens e consulta atualizações a cada 2,5 segundos.
- A Jam de demonstração usa prévias, uma fila em memória por conversa e consultas HTTP periódicas. Aguarde alguns segundos para sincronizar. A Jam termina ao reiniciar o servidor ou após dois minutos sem atualização do anfitrião. Encerre a Jam antes de mudar de conversa. Streaming completo, WebSocket e integração com Android pertencem a etapas posteriores.

## Banco e administração

Para conferir os dados no Workbench, use 127.0.0.1, porta 3310, esquema e usuário vinil_demo. A senha descartável do serviço mysql está no [compose.yaml](compose.yaml). A aplicação não cria administrador com senha padrão.

Para testar o papel ADMIN, crie e confirme uma conta de teste separada. No Workbench, somente em vinil_demo, troque o endereço e o ID pelos dados dessa conta. Confira a linha antes de executar o UPDATE. Saia e faça novo login REST.

```sql
USE vinil_demo;
SELECT id, name, email_verified_at FROM users WHERE email = 'admin@example.test';
UPDATE users SET role_id = (SELECT id FROM roles WHERE name = 'ADMIN')
WHERE id = 123 AND email = 'admin@example.test' AND email_verified_at IS NOT NULL;
```

## API e testes

Consulte o [contrato E01 a E21](../docs/api/COMUNICACAO_API_v0.1.0.md). O cadastro REST também aceita o campo opcional handle. Na web ele é obrigatório. Use letras sem acento, números, ponto ou sublinhado, com uma letra no início e 3 a 30 caracteres no total.

- Use POST /api/v1/auth/login com e-mail e senha. Envie o access token no cabeçalho Authorization com o prefixo Bearer. O acesso dura 10 minutos. A renovação troca o refresh a cada uso e dura 24 horas. Logout da API revoga o refresh enviado. Um access já emitido expira no prazo original.
- Teste GET /api/v1/tracks sem credencial (401), com USER (200) e GET /api/v1/admin/artists com USER (403) ou ADMIN (200). O limite em memória por minuto é de cinco falhas por e-mail e 25 por IP. Reiniciar sem JWT_SECRET definido troca a chave local. O perfil prod exige uma chave própria.
- `mvn clean verify` roda os testes unitários. Os testes de integração MySqlTests só executam se DB_URL indicar um banco isolado **streaming_ci**, com DB_USERNAME e DB_PASSWORD configurados. A suíte cria registros fictícios, usa SMTP simulado e nunca deve apontar para uma base real. O workflow do repositório prepara o banco e também confere a saúde do MySQL e do Mailpit com a aplicação empacotada.
- Não publique credenciais, códigos de acesso, links de confirmação, dados pessoais, tokens, capturas do Mailpit ou logs sensíveis.

## Conectar o MySQL Workbench ao Docker

Em **MySQL Connections**, clique em **+**. Configure apenas uma conexão local.

| Campo | Valor |
| --- | --- |
| Connection Name | Vinil local |
| Connection Method | Standard TCP/IP |
| Hostname | 127.0.0.1 |
| Port | 3310 |
| Username | vinil_demo |
| Password | Use o valor de MYSQL_PASSWORD do serviço mysql no compose.yaml |
| Default Schema | vinil_demo |

Clique em **Test Connection**, depois em **OK** e abra a conexão. Para conferir a instalação, abra [consultas-workbench.sql](consultas-workbench.sql) no editor SQL. Execute primeiro a seção 1. Inicie o Java com o perfil demo, atualize o painel Schemas e só então execute a seção 2.

O MySQL pode estar saudável antes de o Spring Boot criar as tabelas. Se a conexão falhar, confira a porta publicada com `docker compose ps`. A porta 3306 é interna ao contêiner. O volume preserva os dados e a senha da primeira inicialização. Evite apagar o volume para corrigir um problema de senha.

## Revisão visual no Codex

A revisão desta interface usou [Hallmark](https://github.com/nutlope/hallmark) e [Web Design Guidelines](https://github.com/vercel-labs/agent-skills/tree/main/skills/web-design-guidelines). São ferramentas opcionais de desenvolvimento. O aplicativo não depende delas em execução.

Para instalar no Codex da sua máquina, com Node.js disponível, use o terminal na raiz do projeto.

```powershell
npx skills add nutlope/hallmark --skill hallmark --agent codex
npx skills add vercel-labs/agent-skills --skill web-design-guidelines --agent codex
```

Para revisar o acesso e o catálogo, confira o teclado, o modo de movimento reduzido, o contraste e as larguras de 320, 390 e 1440 pixels. O teste deve incluir a onda durante a animação, as mensagens de erro, a ficha de cada álbum e a fila da Jam aberta em duas sessões.
