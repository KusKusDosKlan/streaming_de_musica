# Arquitetura do streaming de música

[Visão geral](../README.md#arquitetura-do-sistema) · [Contrato REST](api/COMUNICACAO_API_v0.1.0.md) · [Operação no Azure](GITHUB-VS-SERVIDOR.md) · [Escopo por versão](ESCOPO_DO_PROJETO.md)

A aplicação Spring Boot reúne a API REST, as páginas Thymeleaf e as regras de negócio. O painel PHP e o aplicativo Android são clientes da API. Esse desenho permite que uma alteração no catálogo passe pelas mesmas verificações de acesso, independentemente da tela que iniciou a operação.

Os fluxos descritos aqui são os previstos para o sistema integrado. O [estado atual](../README.md#estado-atual) separa o código já disponível das validações pendentes.

## Componentes e responsabilidades

| Componente | Responsabilidade | Limite de acesso |
| --- | --- | --- |
| Site Thymeleaf | Montar páginas no Java e manter a sessão do navegador. | Os controllers web chamam os serviços da aplicação diretamente. |
| Android | Consultar o catálogo, tocar áudio e manter cópias privadas por conta. | Acessa a API por HTTPS e os eventos por WSS. Nenhuma credencial de infraestrutura entra no APK. |
| Painel PHP | Autenticar cada administrador, enviar alterações do catálogo e consultar relatórios. | Mantém tokens na sessão do servidor. A API confirma o papel `ADMIN` a cada operação protegida. |
| Java | Validar entradas, autorizar operações, consultar dados, entregar áudio e coordenar chat e Jam. | Define os campos de resposta e resolve cada ID de faixa para um arquivo autorizado. |
| MySQL | Persistir contas, papéis, catálogo, vínculos, histórico e dados de sincronização. | A aplicação usa uma conta de acesso a dados. As migrações usam uma identidade separada em homologação. |
| Blob Storage | Armazenar áudio e capas em contêineres privados. | O cliente solicita o recurso pelo ID. O Java controla o acesso ao arquivo. |

No [código Java](../api-java-backend/src/main/java/com/IEGP3/streamingApp/), os controllers recebem as requisições e os DTOs delimitam os campos de entrada e saída. Os serviços aplicam as regras de negócio. Os repositórios usam JPA para consultar e persistir dados. Essa divisão mantém as regras de autorização compartilhadas entre a API e as páginas.

## Do cadastro do álbum à consulta no celular

Exemplo previsto para um artista existente, com um administrador autenticado no painel e um ouvinte autenticado no Android.

```mermaid
sequenceDiagram
    participant P as Painel PHP
    participant J as Spring Boot
    participant B as MySQL
    participant A as Android
    P->>J: POST /api/v1/admin/albums
    J->>J: Validar administrador e dados
    alt Sem permissão
        J-->>P: 403 · acesso negado
    else Operação autorizada e dados válidos
        J->>B: Gravar álbum e vínculo com artista
        B-->>J: Identificador do álbum
        J-->>P: 201 · álbum criado
        A->>J: GET /api/v1/albums/{id}
        J->>J: Conferir acesso ao catálogo
        J->>B: Consultar álbum
        B-->>J: Metadados
        J-->>A: 200 · detalhes do álbum
    end
```

O site consulta o mesmo serviço de catálogo para renderizar a página. A criação de um álbum não publica automaticamente uma faixa. O envio e a publicação do áudio fazem parte das [tarefas da v0.3.0](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/3).

## Reprodução, Jam e uso offline

| Fluxo | Comportamento esperado | Como verificar |
| --- | --- | --- |
| [Áudio por HTTPS](https://github.com/KusKusDosKlan/streaming_de_musica/issues/30) | A API autoriza o acesso e resolve o arquivo privado. O player usa `Range` para avançar sem baixar tudo de novo. | Comparar os bytes do arquivo e dos trechos. Esperar `200` para leitura integral, `206` com `Content-Range` para intervalo válido e `416` para intervalo impossível. |
| [Chat](https://github.com/KusKusDosKlan/streaming_de_musica/issues/43) | Web e Android trocam mensagens e referências de faixas e playlists. O servidor valida a participação na conversa. | Reconectar, conferir o histórico sem duplicações e negar leitura a outra conta. |
| [Jam](https://github.com/KusKusDosKlan/streaming_de_musica/issues/45) | O anfitrião controla a fila. O servidor distribui faixa, posição, pausa e retomada via WSS. Cada player busca seu áudio por HTTPS. | Medir o desvio entre os dois players após pausa e reconexão. Conferir o encerramento quando o anfitrião sair. |
| [Offline](https://github.com/KusKusDosKlan/streaming_de_musica/issues/40) | O Android guarda downloads completos em área privada. A reprodução local não exige renovação periódica de licença. | Baixar, ativar modo avião, reiniciar o app, reproduzir e remover a cópia. |
| [Sincronização](https://github.com/KusKusDosKlan/streaming_de_musica/issues/39) | O Android mantém uma fila por conta, com ID único por evento. Ao voltar à rede, envia as reproduções com autenticação válida e atualiza os metadados. | Interromper uma confirmação e reenviar. Cada reprodução deve aparecer uma única vez no histórico. |

A validade dos tokens se aplica às chamadas autenticadas. Para adotar o modelo offline, a [tarefa de migração](https://github.com/KusKusDosKlan/streaming_de_musica/issues/37) prevê retirar a obrigatoriedade de `downloads.license_valid_until` em uma nova versão do banco. Preserve o [script V1](../api-java-backend/src/main/resources/db/migration/V1__create_tables.sql).

A [simulação de pagamento](https://github.com/KusKusDosKlan/streaming_de_musica/issues/44) é local e usa dados fictícios. Aprovação, recusa e cancelamento não alteram os papéis de acesso nem geram cobranças.

## Desenvolvimento e homologação

| Recurso | Desenvolvimento local | Homologação no Azure |
| --- | --- | --- |
| Aplicação web e API | Spring Boot na porta `8080` | Azure Container Apps com entrada pública HTTPS e suporte previsto a WSS |
| Painel | PHP em `127.0.0.1:8000` | Container App separado, com entrada interna e acesso administrativo a validar |
| Banco | MySQL no Windows ou em Docker | MySQL 8.4 em uma VM Linux privada |
| Áudio e capas | Diretório de teste e arquivos autorizados | Blob Storage privado com histórico de versões |
| E-mail | Mailpit com SMTP na porta `1025` | Serviço SMTP de teste configurado na aplicação |
| Configuração | Variáveis de processo e chaves temporárias | Identidades gerenciadas e referências protegidas a segredos |

O [guia do Azure](../infra/azure/README.md) descreve a configuração dos serviços. Consulte também os [turnos do banco](../infra/azure/TURNOS.md) antes dos testes de integração.

### O que falta comprovar no Azure

1. **Publicação** — substituir as imagens de demonstração por versões revisadas, conferir a entrada HTTPS e validar o acesso autorizado ao painel interno. Ver [#47](https://github.com/KusKusDosKlan/streaming_de_musica/issues/47).
2. **Isolamento e retomada** — validar as permissões de cada aplicação, a conferência dos turnos e a reconexão do Java após reiniciar o banco. Ver [#46](https://github.com/KusKusDosKlan/streaming_de_musica/issues/46).
3. **Recuperação** — restaurar uma cópia protegida fora da VM, verificar os vínculos entre banco e arquivos, reproduzir pelo app e medir a reversão da versão. O [ensaio isolado](../infra/azure/RECUPERACAO.md) cobre apenas parte da [#48](https://github.com/KusKusDosKlan/streaming_de_musica/issues/48).
4. **Acesso externo** — testar em redes distintas com APK e navegador, incluindo conta, catálogo, mídia, chat, Jam e reconexão. Ver [#49](https://github.com/KusKusDosKlan/streaming_de_musica/issues/49).

A equipe registra o commit testado, o ambiente e o resultado na issue correspondente, sem credenciais ou dados pessoais. Consulte o [guia de publicação e reversão](GITHUB-VS-SERVIDOR.md) e os [critérios da versão final](https://github.com/KusKusDosKlan/streaming_de_musica/milestone/7).
