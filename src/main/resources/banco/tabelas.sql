-- Tabelas da API. Rodam a cada partida e só criam o que ainda não existe.
-- No Render, o banco é dividido com o Keycloak: as tabelas da API ficam na área (schema) "api".
CREATE SCHEMA IF NOT EXISTS api;

CREATE TABLE IF NOT EXISTS api.foto_de_perfil (
    -- O identificador da pessoa no Keycloak: o mesmo "id" que /auth/eu devolve.
    id_do_usuario VARCHAR(64) PRIMARY KEY,
    -- image/jpeg ou image/png, descoberto pelos primeiros bytes do arquivo (não pelo que o navegador diz).
    tipo VARCHAR(20) NOT NULL,
    conteudo BYTEA NOT NULL,
    atualizada_em TIMESTAMP WITH TIME ZONE NOT NULL
);
