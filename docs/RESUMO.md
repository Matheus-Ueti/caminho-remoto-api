# Caminho Remoto — Resumo do projeto (API)

Atualizado em 06/12/2026, com a foto de perfil. Este arquivo complementa o `README.md` deste repositório e o `docs/contexto-funcional.md` do front, que conta como o site conversa com a API.
Repositório da API: `Matheus-Ueti/caminho-remoto-api`. Repositório do front: `Matheus-Ueti/caminho-remoto`.

## 1. O que é

O Caminho Remoto é uma plataforma brasileira que reúne vagas de emprego home office e cursos de qualificação para essas vagas, com um programa de afiliados que divulga os cursos.

O público são brasileiros em busca do primeiro emprego ou de recolocação, que querem trabalhar de casa. Muitos chegam pelo celular, vindos de vídeos do YouTube Shorts.

O ciclo do produto: a pessoa vê uma vaga remota, descobre o que estudar, faz o curso e recebe certificado, e então se candidata à vaga.

## 2. As peças do sistema

| Peça | Tecnologia | Porta | Repositório |
| --- | --- | --- | --- |
| Front (site) | Next.js 16, React 19, TypeScript | 3000 | `Matheus-Ueti/caminho-remoto` |
| API (backend) | Java 21, Spring Boot 4.1 | 8080 | `Matheus-Ueti/caminho-remoto-api` |
| Login | Keycloak 26 (programa pronto) | 8180 | sem repositório próprio (a configuração e o `keycloak/Dockerfile` ficam neste repositório) |
| Banco | H2 nesta máquina; Postgres no Render (o mesmo do Keycloak) | — | as tabelas da API ficam neste repositório (`banco/tabelas.sql`) |

Publicado desde 06/12/2026, de forma provisória: o site na Vercel (https://caminho-remoto.vercel.app) e a API no Render, no plano gratuito (https://caminho-remoto-api.onrender.com). Desde a noite do mesmo dia, o login também funciona lá: o Keycloak roda no Render (https://caminho-remoto-keycloak.onrender.com), com um banco Postgres gratuito do Render, criados pelo `render.yaml`. A foto de perfil usa esse mesmo banco, numa área separada (`api`), e com ela a API também passa a ser descrita no `render.yaml`, para receber os dados do banco sem ninguém digitar a senha. O site chama a API por `/api`, e a Vercel repassa para o Render, porque o cookie da sessão não passa entre `vercel.app` e `onrender.com` (detalhes no README, seção "Hospedagem (Render)").

## 3. O que a API faz hoje

### Vagas

Fonte escolhida: **Jooble Brasil** (`br.jooble.org`), API gratuita.

Fontes descartadas:

- O Jooble global só trazia vagas dos EUA.
- A Adzuna não é gratuita.
- A Careerjet exige cadastro de parceiro e não confirma o Brasil.
- A Gupy não tem API pública.

Como funciona:

- Busca "home office" e "trabalho remoto", 5 páginas de cada, sem repetidas: cerca de 200 vagas reais.
- Busca no Jooble a cada uma semana e meia (desde 06/12/2026; antes, a cada 6 horas). As vagas ficam guardadas no banco: ao subir ou acordar no Render, a API usa as guardadas.
- Por quê: o Jooble tem limite de pedidos por dia. Com as vagas só na memória, cada deploy e cada vez que a API acordava faziam uma busca nova, e em 06/12/2026 a chave estourou o limite (`429 Daily request limit exceeded`); o site ficou sem vagas até o limite voltar.
- Se o Jooble falhar, mantém as vagas anteriores e tenta de novo depois (a API confere de hora em hora enquanto está acordada).
- As mensagens de erro do Jooble não mostram a chave (ela vai no endereço do pedido).
- Vaga sem empresa aparece como "Empresa não informada".

### Foto de perfil (06/12/2026)

- `GET`, `PUT` e `DELETE /perfil/foto`, só para quem está logado. A foto é de quem está na sessão: não há id no endereço.
- Fica no banco, na tabela `api.foto_de_perfil` (uma por pessoa, ligada ao `id` do Keycloak).
- Aceita JPG ou PNG de até 2 MB, conferido pelos primeiros bytes. O site reduz a foto antes de enviar (640 px, cerca de 100 KB).
- Nesta máquina e nos testes, o banco é o H2 (sem instalar nada). No Render, é o Postgres que já existia para o Keycloak, numa área separada (`api`), escolhido pelo dono.
- Se o banco estiver fora do ar, a API sobe do mesmo jeito: as vagas continuam (só na memória) e só a foto falha.

### Rotas públicas

| Rota | O que faz |
| --- | --- |
| `GET /vagas` | Lista as vagas. Aceita `?busca=` para filtrar pelo título |
| `GET /vagas/{id}` | Detalhe de uma vaga |

### Rotas de login e da pessoa logada

| Rota | O que faz |
| --- | --- |
| `GET /oauth2/authorization/keycloak` | Abre o login do Keycloak (`?cadastro=true` abre o de criar conta) |
| `GET /auth/eu` | Quem está logado: `id`, `nome` e `email` (401 se ninguém) |
| `GET /auth/sair` | Encerra a sessão na API e no Keycloak e volta para o site |
| `GET`, `PUT` e `DELETE /perfil/foto` | A foto de perfil de quem está logado |

### Segurança

- A rota `/error` foi liberada, para que erros reais não apareçam como "401".
- O login é feito pelo Keycloak (porta 8180). A configuração dele fica neste repositório, na pasta `keycloak`.
- Login testado de ponta a ponta com o front novo em 06/12/2026 (Keycloak 26.8.2 e JDK 25): criar conta (`?cadastro=true` vira `prompt=create`), entrar, senha errada, sair (encerra também no Keycloak) e `/auth/eu`. Os tokens ficam na API; o navegador só recebe o cookie `JSESSIONID`.
- No site publicado, o login foi conferido em 06/12/2026 sem digitar senha: o repasse `/api` da Vercel, o cookie da sessão e o segredo da API no Keycloak. O teste completo, com senha, fica com o dono.
- O realm já nasce com o tema de login do site (`"loginTheme": "caminho-remoto"`). O tema fica no repositório do front, em `tema-keycloak/`.

## 4. Configuração

- A chave do Jooble fica na variável de ambiente `JOOBLE_API_KEY`. Ela não vai para o GitHub.
- Com o antivírus Avast, a API precisa subir com a opção `-Djavax.net.ssl.trustStoreType=Windows-ROOT`.
- O banco: nesta máquina, um H2 na pasta `dados/` (fora do Git). No Render, o perfil `postgres` e as variáveis `BANCO_*`, trazidas do banco pelo `render.yaml`, sem ninguém digitar a senha.
- A porta vem da variável `PORT` (padrão 8080). No Render, a chave do Jooble fica nas variáveis do serviço, e o `Dockerfile` monta a imagem (passo a passo no README, seção "Hospedagem").

## 5. Como rodar

1. `keycloak\iniciar-keycloak.cmd`, nesta pasta (porta 8180). O Keycloak fica extraído em `ProjetoClaudio/keycloak`.
2. Na pasta da API (porta 8080):
   ```
   ./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Djavax.net.ssl.trustStoreType=Windows-ROOT"
   ```
3. Na pasta do front, `../projetosClaudio/caminho-remoto` (porta 3000):
   ```
   npm run dev
   ```

Na máquina de desenvolvimento, o Java não está no PATH: o Keycloak e a API rodam com o JDK 25 em `~/.jdks/openjdk-25`.

O banco da foto de perfil (H2) é criado sozinho na pasta `dados/`. Testes: `./mvnw test` (20 testes), sem precisar do Keycloak, de internet ou de banco instalado.

## 6. Limitações atuais

- As vagas guardadas podem ter até uma semana e meia: algum anúncio pode ter fechado antes da próxima busca.
- As vagas do Jooble não trazem competências, então a ligação entre vaga e curso ainda não existe de verdade.
- O programa de afiliados ainda não está na API: hoje ele vive no front, com dados em memória.
- Não há pagamento real nem saque.
- No plano gratuito do Render, a API e o Keycloak dormem depois de 15 minutos sem visitas e levam cerca de 1 minuto para acordar. Nesse tempo, o site publicado não mostra as vagas e o login demora.
- As sessões de login ficam na memória da API: quando ela dorme ou é publicada de novo, quem estava logado precisa entrar outra vez.
- O banco do Keycloak e da API é o Postgres gratuito do Render, que vence em 05/01/2027 e é apagado 14 dias depois, com as contas e as fotos de perfil.
- No Render, a API conectou no Postgres em 06/12/2026, sem avisos, mas ninguém enviou uma foto lá ainda. As vagas guardadas foram testadas com o H2.

## 7. Decisões em aberto

- Afiliados na API (próximo passo): onde guardar os dados (agora já existe um banco, o mesmo da foto de perfil) e como reconhecer o afiliado (login do Keycloak ou cookie).
- Banco de dados definitivo. Por enquanto, a foto de perfil fica no Postgres gratuito do Render, o mesmo do Keycloak.
- Percentuais de comissão, prazo de atribuição e regras de saque.
- Meio de pagamento e servidor de e-mail.
- Hospedagem definitiva. Hoje é provisória (API no Render gratuito, site na Vercel). Falta decidir o que fazer com a API e o Keycloak que dormem: o site guardar a última lista de vagas, um acesso automático a cada 10 minutos ou o plano pago do Render.
- Profissões do MVP e nome final do projeto.
- Como ligar cada vaga a um curso.

## 8. O que o front espera da API

- O login: "Entrar" leva o navegador para `/oauth2/authorization/keycloak` (com `?cadastro=true` para criar conta) e "Sair" para `/auth/sair`. Depois do login, a API manda a pessoa para `/aluno` do site.
- O site pergunta quem está logado em `/auth/eu`, do navegador, com o cookie da sessão, e protege a área do aluno no navegador.
- No site publicado, o navegador chama a API por `/api` (`https://caminho-remoto.vercel.app/api`), e a Vercel repassa para o Render.
- O front lista as vagas em `/vagas` (20 por página), mostra 6 na Home e usa a busca pelo título.
- A página da vaga leva o usuário ao anúncio original, em site parceiro.
- O perfil envia, mostra e apaga a foto por `/perfil/foto`, do navegador, com o cookie da sessão.
- Regras de conteúdo do projeto: textos em português do Brasil, linguagem simples e nada que prometa emprego, salário, aprovação ou ganho financeiro.

## 9. Próximos passos sugeridos

1. Juntar o PR da branch `vagas-guardadas`. Quando o limite do Jooble voltar, conferir no log do Render "Vagas atualizadas" e, depois que a API dormir e acordar, "Vagas guardadas no banco" (sem nova busca).
2. Decidir onde guardar os dados dos afiliados e como identificá-los.
3. Levar o programa de afiliados do front para a API.
4. Escolher o banco de dados definitivo.
5. Definir comissão, prazo de atribuição e regras de saque.
6. Escolher meio de pagamento e a hospedagem definitiva.
7. Definir como relacionar vagas e cursos.
8. Antes de 05/01/2027, trocar o banco do Keycloak e da API (o Postgres gratuito do Render vence, com as contas e as fotos).
9. Guardar o resto do perfil (dados pessoais e endereço) no mesmo banco da foto.
