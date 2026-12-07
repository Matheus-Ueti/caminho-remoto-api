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

-- As vagas do Jooble guardadas, para a API não buscar tudo de novo cada vez que acorda no Render
-- (o Jooble tem limite de pedidos por dia). Só são trocadas quando passa o intervalo de atualização.
CREATE TABLE IF NOT EXISTS api.vaga (
    id VARCHAR(200) PRIMARY KEY,
    -- A ordem em que o Jooble devolveu as vagas, mantida na lista.
    posicao INTEGER NOT NULL,
    titulo VARCHAR,
    empresa VARCHAR,
    localizacao VARCHAR,
    salario VARCHAR,
    resumo VARCHAR,
    link VARCHAR,
    atualizada_em VARCHAR
);

-- Quando as vagas guardadas foram buscadas (uma linha por fonte; hoje, só "jooble").
CREATE TABLE IF NOT EXISTS api.busca_de_vagas (
    fonte VARCHAR(30) PRIMARY KEY,
    feita_em TIMESTAMP WITH TIME ZONE NOT NULL
);
