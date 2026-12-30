-- Links da API continuam com code_hash nulo. O código web nunca é persistido em claro.
ALTER TABLE verification_tokens
    ADD code_hash VARCHAR(100) NULL,
    ADD failures INT NOT NULL DEFAULT 0;
