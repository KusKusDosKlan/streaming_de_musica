-- 1. Pode executar assim que o contêiner MySQL estiver saudável.
USE vinil_demo;
SELECT DATABASE() AS banco, VERSION() AS versao;
SHOW TABLES;

-- 2. Execute depois de iniciar o Spring Boot com o perfil demo.
SELECT installed_rank, version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;

SELECT t.id, t.title AS faixa, a.name AS artista, t.duration_seconds AS segundos
FROM tracks AS t
JOIN artists AS a ON a.id = t.artist_id
ORDER BY t.id
LIMIT 20;

SELECT COUNT(*) AS contas, COUNT(email_verified_at) AS confirmadas FROM users;
