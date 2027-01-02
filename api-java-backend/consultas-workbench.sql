-- 1. Execute quando o MySQL estiver pronto para receber conexões.
USE vinil_demo;
SELECT DATABASE() AS banco, VERSION() AS versao;
SHOW TABLES;

-- 2. Inicie a aplicação com o perfil demo antes de consultar as tabelas.
SELECT installed_rank, version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;

SELECT t.id, t.title AS faixa, a.name AS artista, t.duration_seconds AS segundos
FROM tracks AS t
JOIN artists AS a ON a.id = t.artist_id
ORDER BY t.id
LIMIT 20;

SELECT COUNT(*) AS contas, COUNT(email_verified_at) AS confirmadas FROM users;
