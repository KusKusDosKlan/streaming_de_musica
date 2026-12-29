-- Somente no perfil demo e em catálogo vazio.
SET @seed = (SELECT COUNT(*) = 0 FROM tracks);
INSERT INTO artists(name) SELECT 'Lia Rosa' WHERE @seed;
SET @lia = LAST_INSERT_ID();
INSERT INTO artists(name) SELECT 'Tom do Sul' WHERE @seed;
SET @tom = LAST_INSERT_ID();
INSERT INTO artists(name) SELECT 'Caio Torres' WHERE @seed;
SET @caio = LAST_INSERT_ID();
INSERT INTO albums(title, artist_id) SELECT 'À meia-luz',@lia WHERE @seed;
SET @album = LAST_INSERT_ID();
INSERT INTO tracks(title,artist_id,album_id,duration_seconds,file_path,bitrate_kbps)
    SELECT 'Perto de mim',@lia,@album,22,'demo/0',96 WHERE @seed
    UNION ALL SELECT 'Baía azul',@tom,NULL,22,'demo/1',96 WHERE @seed
    UNION ALL SELECT 'Do lado de cá',@caio,NULL,22,'demo/2',96 WHERE @seed;
