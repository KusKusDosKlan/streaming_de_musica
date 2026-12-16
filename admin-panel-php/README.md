# Painel administrativo PHP MVC

O painel consome a API Java por HTTP local e HTTPS na homologação. O acesso ao MySQL e as regras de autorização ficam no Java.

## Agora

Confira [o ambiente de desenvolvimento](../docs/ambiente/EXECUCAO_LOCAL.md). Execute `composer install` e `php -S 127.0.0.1:8000 -t public` nesta pasta. A página inicial é estática. Apenas `public/` pode ser exposta pelo servidor web. O Composer cria `vendor/` localmente.

## Depois do aceite Java · Issue #18

Configure `STREAMING_API_BASE_URL` com o prefixo `/api/v1/`. O cliente inicial ainda exige `STREAMING_ADMIN_API_TOKEN`. Esse mecanismo é provisório e deve ser removido junto da referência de configuração na #18 antes de publicar o painel.

Implementar login individual pela API, tokens na sessão do servidor, proteção CSRF, logout e consulta administrativa com tratamento de erros. A API confirma o papel ADMIN. Não enviar a senha do banco ou tokens de API ao navegador. O upload pertence a uma etapa posterior.

[Plano da equipe](../docs/PLANO-v0.1.0.md) · [Contrato da API](../docs/api/COMUNICACAO_API_v0.1.0.md)
