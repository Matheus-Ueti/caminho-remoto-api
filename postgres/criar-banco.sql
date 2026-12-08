-- Usuário e banco do Keycloak e da API nesta máquina, com os mesmos nomes do Render
-- (banco "keycloak", usuário "keycloak"): as tabelas do Keycloak ficam na área "public",
-- e as da API, na área "api", que ela mesma cria ao subir.
-- Rodado uma vez pelo preparar-postgres.cmd, que passa a senha na variável senha_do_banco.
CREATE ROLE keycloak LOGIN PASSWORD :'senha_do_banco';
CREATE DATABASE keycloak OWNER keycloak;
