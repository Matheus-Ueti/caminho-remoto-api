# Caminho Remoto API

Backend do Caminho Remoto, em Java 21 e Spring Boot 4. Cuida de três coisas:

- **Autenticação:** feita pelo **Keycloak** (um servidor de login pronto). A API faz a ponte entre o site e o Keycloak.
- **Vagas home office:** busca vagas do Brasil no **Jooble** e entrega ao site.
- **Foto de perfil:** guarda a foto de cada pessoa num banco de dados (PostgreSQL nesta máquina e no Render).

## O que precisa estar rodando

| Serviço  | Porta | Pasta                                 | Como subir                      |
| -------- | ----- | ------------------------------------- | ------------------------------- |
| PostgreSQL | 5432 | `../postgres` (fora dos repositórios) | ligado sozinho pelos dois scripts abaixo |
| Keycloak | 8180  | `../keycloak` (fora dos repositórios) | `keycloak\iniciar-keycloak.cmd` |
| API      | 8080  | esta pasta                            | `iniciar-api.cmd` (ou `./mvnw spring-boot:run`) |
| Site     | 3000  | `../projetosClaudio/caminho-remoto`   | `npm run dev`                   |

Suba nessa ordem, cada um num terminal. Depois abra **http://localhost:3000**.
Com o antivírus Avast, suba a API com o comando da seção [Vagas](#vagas-jooble), senão a busca de vagas falha.
A API não tem páginas: se você abrir `http://localhost:8080` direto, ela responde 401, e isso é normal.

## Como instalar (uma vez)

1. **JDK 21** (ex.: Temurin, em adoptium.net). Não precisa instalar o Maven: o projeto usa o `mvnw`.
2. **Keycloak 26:** baixe o `.zip` em github.com/keycloak/keycloak/releases e extraia numa pasta
   chamada `keycloak`, ao lado desta pasta (`ProjetoClaudio/keycloak`). O guia oficial da 26.8 pede o
   JDK 25. Testado em 06/12/2026 com o Keycloak 26.8.2 e o JDK 25, que também compila e roda a API.
3. **Tema de login:** copie a pasta `tema-keycloak/caminho-remoto` do site para `ProjetoClaudio/keycloak/themes/`.
   O realm já usa esse tema. Sem a pasta, o login funciona, mas com as telas padrão do Keycloak.
4. **Antivírus com inspeção de HTTPS (ex.: Avast):** se o Maven der erro `PKIX path building failed`,
   rode uma vez `setx MAVEN_OPTS "-Djavax.net.ssl.trustStoreType=Windows-ROOT"` e reabra o terminal.
   Isso faz o Java usar os certificados do Windows.
5. **PostgreSQL 17:** baixe o zip para Windows em www.enterprisedb.com/download-postgresql-binaries, extraia
   numa pasta chamada `postgres`, ao lado desta (para ficar `ProjetoClaudio/postgres/pgsql/bin/postgres.exe`), e
   rode uma vez `postgres\preparar-postgres.cmd`. Não precisa ser administrador. Sem ele, o Keycloak e a API usam
   o H2 de cada um. Detalhes em [Banco desta máquina](#banco-desta-máquina-postgresql).

O Keycloak é um programa pronto, feito com outra tecnologia por dentro (Quarkus). Nós não mexemos no
código dele: só o configuramos pelo arquivo `keycloak/realm-caminho-remoto.json`.

## Keycloak

- **Console de administração:** http://localhost:8180, usuário **`admin`**, senha **`admin`**.
  **Somente para desenvolvimento**: troque antes de colocar no ar.
- O script `keycloak/iniciar-keycloak.cmd` importa o arquivo `keycloak/realm-caminho-remoto.json`,
  que cria o espaço do projeto (o "realm" `caminho-remoto`):
  - cadastro aberto, com o e-mail como nome de usuário;
  - telas em português;
  - a API cadastrada como cliente (`caminho-remoto-api`), com PKCE obrigatório;
  - "esqueci a senha" desligado, porque ainda não há servidor de e-mail configurado;
  - as telas de login com o tema `caminho-remoto`, do site.
- O realm só é importado quando ainda não existe. Num Keycloak que já tinha o realm, escolha o tema no
  console: realm `caminho-remoto` › **Realm settings** › **Themes** › **Login theme**.
- As contas criadas ficam salvas no banco do Keycloak, mesmo depois de reiniciar: o PostgreSQL desta máquina,
  quando preparado, ou o H2 do próprio Keycloak (`../keycloak/data/h2`).
- Para ver as contas: entre no console, troque o realm para `caminho-remoto` e abra **Users**.

## Como o login funciona

1. O site leva a pessoa para `GET /oauth2/authorization/keycloak` na API (com `?cadastro=true`, para criar conta).
2. A API manda a pessoa para a tela de login do Keycloak.
3. Depois do login, o Keycloak devolve a pessoa para a API (`/login/oauth2/code/keycloak`).
4. A API guarda quem está logado numa **sessão** (cookie `JSESSIONID`, protegido) e manda a pessoa para `/aluno` no site.
5. O site pergunta `GET /auth/eu` para saber quem está logado. O `fetch` precisa de `credentials: 'include'`.

Os tokens do Keycloak ficam só na API e nunca chegam ao navegador.

## Rotas

| Método | Rota                             | O que faz                                                                 |
| ------ | -------------------------------- | ------------------------------------------------------------------------- |
| GET    | `/oauth2/authorization/keycloak` | Abre a tela de login do Keycloak (`?cadastro=true`: criar conta)          |
| GET    | `/auth/eu`                       | Devolve `id`, `nome` e `email` de quem está logado (401 se ninguém)       |
| GET    | `/auth/sair`                     | Encerra o login na API e no Keycloak e volta para o site                  |
| GET    | `/vagas`                         | Lista as vagas, sem precisar de login (`?busca=texto` filtra pelo título) |
| GET    | `/vagas/{id}`                    | Devolve uma vaga (404 se não existe)                                      |
| GET    | `/perfil/foto`                   | A foto de quem está logado (404 se ainda não tem)                         |
| PUT    | `/perfil/foto`                   | Guarda a foto enviada no corpo (JPG ou PNG, até 2 MB) no lugar da anterior |
| DELETE | `/perfil/foto`                   | Apaga a foto de quem está logado                                          |

A de entrar e a de sair são criadas pelo Spring Security. As outras estão nos nossos controllers.
As de `/perfil/foto` precisam de login (401 para quem não está logado).

## Vagas (Jooble)

As vagas vêm do **Jooble Brasil** (`br.jooble.org`), um site que junta vagas de vários outros.

- **Quando busca:** a cada **uma semana e meia** (10 dias e 12 horas), ou ao subir se ainda não houver vagas
  guardadas. Enquanto fica acordada, a API confere de hora em hora se o prazo já passou.
- **O que busca:** "home office" e "trabalho remoto", 5 páginas de 30 vagas cada. As repetidas saem, e ficam
  cerca de **200 vagas**.
- **Onde guarda:** na memória e **no banco** (tabelas `api.vaga` e `api.busca_de_vagas`). Ao subir ou acordar,
  a API usa as guardadas, sem chamar o Jooble, que tem **limite de pedidos por dia**. Em 06/12/2026, com as
  vagas só na memória, cada deploy e cada vez que a API acordava no Render faziam uma busca nova, e a
  chave estourou o limite (`429 Daily request limit exceeded`).
- **Se o Jooble falhar:** ficam as vagas anteriores, e a API tenta de novo na conferência seguinte. Sem a
  chave, as guardadas também ficam. Com o banco fora do ar, as vagas funcionam só na memória.
- **A chave fora do log:** o endereço do Jooble leva a chave no fim, então as mensagens de erro trocam a chave
  por `[chave]`.
- **Empresa não informada:** aparece esse texto quando o Jooble não traz a empresa.
- **Candidatura:** acontece no site original da vaga (campo `link`).

Como configurar:

- **Chave:** precisa ser do Jooble **Brasil**. A chave do `jooble.org` (global) só traz vagas dos EUA.
  Peça em https://br.jooble.org/api/about e rode uma vez `setx JOOBLE_API_KEY "sua-chave"`, depois reabra o terminal.
- **Sem a chave:** a API sobe normalmente, e `/vagas` devolve as vagas guardadas no banco desta máquina (ou
  uma lista vazia, se nunca houve busca).
- **Ajustes:** palavras buscadas, local, número de páginas e intervalo ficam no `application.properties`.
- **Avast:** se o log mostrar `PKIX path building failed`, suba a API assim:
  `./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Djavax.net.ssl.trustStoreType=Windows-ROOT"`

## Banco de dados (foto de perfil e vagas guardadas)

- **Nesta máquina:** o **PostgreSQL** desta máquina, com o perfil `postgres`, que o `iniciar-api.cmd` liga (veja
  a seção abaixo). Sem ele preparado, um banco **H2** guardado na pasta `dados/` (fora do Git), criado sozinho.
- **Nos testes:** um H2 só na memória (`src/test/resources/config/application.properties`).
- **No Render:** o **Postgres** do Render, o mesmo banco do Keycloak, com o perfil `postgres` do Spring
  (`application-postgres.properties`) e as variáveis `BANCO_*`, que o `render.yaml` traz do próprio banco.
  As tabelas da API ficam numa área separada (o schema `api`), longe das tabelas do Keycloak.
- **Tabelas:** `src/main/resources/banco/tabelas.sql`, rodado pela `PreparacaoDoBanco` a cada partida (só cria o
  que falta). Se o banco estiver fora do ar, a API sobe do mesmo jeito: as vagas funcionam (só na memória) e só a
  foto falha.
- **A foto:** uma por pessoa, ligada ao `id` do Keycloak (o mesmo de `/auth/eu`), que vem da sessão e nunca
  do endereço. A API aceita JPG ou PNG de até 2 MB e confere o formato pelos primeiros bytes do arquivo.
  O site reduz a foto antes de enviar (640 px, JPG, cerca de 100 KB).

## Banco desta máquina (PostgreSQL)

Desde 07/12/2026, o Keycloak e a API desta máquina guardam tudo num **PostgreSQL 17** portátil, como no Render:
as contas e as senhas (Keycloak), as fotos de perfil e as vagas guardadas (API). Os nomes são os mesmos do Render:
banco `keycloak` e usuário `keycloak`, com as tabelas do Keycloak na área `public` e as da API na área `api`.

| O quê             | Onde                                                                         |
| ----------------- | ---------------------------------------------------------------------------- |
| Programa          | `../postgres/pgsql` (PostgreSQL 17 e pgAdmin 4, do zip da EDB)               |
| Dados e log       | `../postgres/dados` e `../postgres/log/postgres.log`                         |
| Usuários e senhas | `../postgres/acesso.txt`, fora do Git (não compartilhe)                      |
| Endereço          | `localhost`, porta 5432. Só aceita conexões deste computador, sempre com senha |

- **`postgres\preparar-postgres.cmd`** (uma vez): sorteia as senhas, cria o banco, o usuário `keycloak` e o banco
  `keycloak` (`postgres/criar-banco.sql`), grava o `acesso.txt` e o pgpass do Windows
  (`%APPDATA%\postgresql\pgpass.conf`) e cadastra o servidor "Caminho Remoto (local)" no pgAdmin.
- **`postgres\iniciar-postgres.cmd`** e **`postgres\parar-postgres.cmd`**: ligam e desligam o banco. Ele roda numa
  janela escondida, então não desliga quando o terminal do Keycloak fecha ou recebe Ctrl+C. O
  `keycloak\iniciar-keycloak.cmd` e o `iniciar-api.cmd` ligam o banco sozinhos.
- **`postgres\abrir-pgadmin.cmd`**: liga o banco e abre o pgAdmin, que entra sem pedir senha. O usuário `postgres` é
  o administrador do banco.
- **Logins e senhas das pessoas:** pelo console do Keycloak (realm `caminho-remoto` › **Users**), e não direto no
  banco: o Keycloak guarda só o hash da senha. No pgAdmin dá para ver as contas (tabela `user_entity`).
- **Senha de um usuário do banco:** troque no pgAdmin (**Login/Group Roles**) e depois no `acesso.txt` e no pgpass.

Este banco só existe nesta máquina: o site publicado continua com o Postgres do Render.

## Estrutura

```
src/main/java/br/com/caminhoremoto/api/
  config/
    SegurancaConfig.java            Regras de segurança, login com Keycloak, sair e CORS
    ResolvedorDoPedidoDeLogin.java  Liga o PKCE e a opção "?cadastro=true"
    SaidaDoKeycloak.java            Ao sair, encerra o login também no Keycloak
    PreparacaoDoBanco.java          Cria as tabelas ao subir, sem derrubar a API se o banco cair
  autenticacao/
    AutenticacaoController.java     Rota /auth/eu
    dto/UsuarioResponse.java        O que a API devolve sobre quem está logado
  vagas/
    VagasController.java            Rotas /vagas e /vagas/{id}
    CatalogoDeVagas.java            As vagas do site; busca no Jooble só a cada semana e meia
    VagasGuardadas.java             Lê e grava as vagas no banco (api.vaga e api.busca_de_vagas)
    Vaga.java                       Formato da vaga devolvida ao site
    jooble/ClienteJooble.java       Busca as vagas no Jooble Brasil
  perfil/
    FotoDePerfilController.java     Rotas /perfil/foto (buscar, guardar e apagar)
    FotosDePerfil.java              Lê e grava a foto na tabela api.foto_de_perfil
    FotoDePerfil.java               O tipo (JPG ou PNG) e os bytes da foto
src/main/resources/
  application.properties            Configurações (banco H2 nesta máquina)
  application-postgres.properties   Banco Postgres do Render (perfil "postgres")
  banco/tabelas.sql                 Tabelas da API
keycloak/
  realm-caminho-remoto.json         Configuração do Keycloak para este projeto
  iniciar-keycloak.cmd              Sobe o Keycloak na porta 8180 (com o PostgreSQL local quando preparado)
  Dockerfile                        Imagem do Keycloak para o Render, com o tema e o realm
  iniciar-no-render.sh              Liga o Keycloak com o endereço e a porta do Render
render.yaml                         Banco, Keycloak e API no Render (veja "Hospedagem")
iniciar-api.cmd                     Sobe a API nesta máquina, com o PostgreSQL local quando preparado
postgres/
  preparar-postgres.cmd             Prepara o PostgreSQL desta máquina (uma vez)
  iniciar-postgres.cmd              Liga o banco, em segundo plano
  parar-postgres.cmd                Desliga o banco
  abrir-pgadmin.cmd                 Liga o banco e abre o pgAdmin
  ler-acesso.cmd                    Lê ../postgres/acesso.txt (usado pelos outros scripts)
  criar-banco.sql                   Usuário e banco "keycloak", como no Render
```

## Configurações (`application.properties`)

| Propriedade                              | Para quê                                                                         |
| ---------------------------------------- | -------------------------------------------------------------------------------- |
| `server.port`                            | Porta da API: a da variável `PORT` (hospedagem) ou a 8080                        |
| `autenticacao.front.origem`              | Endereço do site (variável `ENDERECO_DO_SITE`): quem chama a API e para onde a pessoa volta |
| `keycloak.endereco`                      | Endereço do realm no Keycloak (variável `KEYCLOAK_ENDERECO`)                     |
| `...registration.keycloak.redirect-uri`  | Para onde o Keycloak devolve a pessoa (variável `ENDERECO_DE_RETORNO_DO_LOGIN`)  |
| `server.servlet.session.cookie.secure`   | Cookie da sessão só em HTTPS (variável `COOKIE_SO_EM_HTTPS`, `true` no Render)   |
| `...registration.keycloak.client-secret` | Segredo da API no Keycloak. Em produção, use a variável `KEYCLOAK_CLIENT_SECRET` |
| `vagas.intervalo-de-atualizacao`         | De quanto em quanto tempo busca vagas novas no Jooble (`P10DT12H` = uma semana e meia) |
| `vagas.intervalo-de-conferencia`         | Com a API acordada, de quanto em quanto tempo confere se o prazo acima passou (`PT1H`) |
| `jooble.endereco`                        | Endereço da API do Jooble Brasil                                                 |
| `jooble.chave`                           | Chave do Jooble, lida da variável `JOOBLE_API_KEY`                               |
| `jooble.palavras-chave`                  | Palavras buscadas, separadas por vírgula                                         |
| `jooble.paginas`                         | Páginas buscadas por palavra-chave (30 vagas cada)                               |
| `spring.datasource.*`                    | Banco da foto de perfil: H2 em `dados/` nesta máquina; no Render, o Postgres (perfil `postgres`, variáveis `BANCO_*`) |
| `spring.datasource.hikari.*`             | No máximo 3 conexões (o banco é dividido com o Keycloak) e 5 s de espera         |

## Hospedagem (Render)

O site publicado fica na Vercel (`https://caminho-remoto.vercel.app`). Esta API e o Keycloak rodam no
**Render**, no plano gratuito, por Docker (o Render roda Java por Docker):

| Serviço | Como foi criado | Endereço |
| --- | --- | --- |
| API (`Dockerfile`) | pelo painel e, desde 06/12/2026, descrita no `render.yaml` | `https://caminho-remoto-api.onrender.com` |
| Keycloak (`keycloak/Dockerfile`) | pelo `render.yaml` | `https://caminho-remoto-keycloak.onrender.com` |
| Banco do Keycloak e da API (Postgres) | pelo `render.yaml` | só dentro do Render |

**Por que o site chama a API por `/api`:** o site (`vercel.app`) e a API (`onrender.com`) são sites
diferentes, e o navegador não manda o cookie da sessão (`JSESSIONID`, `SameSite=Lax`) de um para o
outro nas chamadas do JavaScript. Por isso o navegador fala só com o site, em `/api/...`, e a Vercel
repassa para a API (o `rewrites` do `next.config.ts` do front). Para o navegador, a sessão é do próprio
site. O Keycloak devolve a pessoa para `https://caminho-remoto.vercel.app/api/login/oauth2/code/keycloak`,
que também passa pela Vercel e chega aqui.

### API

A API foi criada pelo painel, com os passos abaixo. Para receber a senha do banco sem ninguém digitá-la, ela
passou a ser descrita também no `render.yaml`: o Render aplica o Blueprint a um serviço que já existe quando
o nome é o mesmo. Por isso o `render.yaml` repete as configurações do painel (se alguma faltar, o Render usa
o valor padrão). Num Render novo, o Blueprint cria a API junto com o resto, e só falta preencher a
`JOOBLE_API_KEY` no painel.

1. No Render: **New › Web Service › Public Git Repository**, com o endereço deste repositório no GitHub.
2. **Language:** Docker. **Branch:** `main`. **Region:** Virginia (a mesma da Vercel). **Instance type:** Free.
3. **Environment Variables:**
   - `JOOBLE_API_KEY`: a chave do Jooble.
   - `ENDERECO_DO_SITE`: `https://caminho-remoto.vercel.app`
   - `KEYCLOAK_ENDERECO`: `https://caminho-remoto-keycloak.onrender.com/realms/caminho-remoto`
   - `ENDERECO_DE_RETORNO_DO_LOGIN`: `https://caminho-remoto.vercel.app/api/login/oauth2/code/keycloak`
   - `COOKIE_SO_EM_HTTPS`: `true`
   - Em **Environment Groups**, ligue o grupo `caminho-remoto-login` (traz o `KEYCLOAK_CLIENT_SECRET`).
   - `SPRING_PROFILES_ACTIVE` (`postgres`) e `BANCO_HOST`, `BANCO_PORTA`, `BANCO_NOME`, `BANCO_USUARIO` e
     `BANCO_SENHA` vêm do `render.yaml` (os dados do banco, pelo `fromDatabase`).
4. Confira `https://caminho-remoto-api.onrender.com/vagas`: deve devolver a lista.

### Keycloak e banco

1. No Render: **New › Blueprint**, com este repositório. O Render lê o `render.yaml` e cria o banco,
   o Keycloak e o grupo de variáveis `caminho-remoto-login`, gerando as senhas sozinho.
2. O tema das telas de login vem do repositório do front, ramo `main`, na hora do build da imagem.
   Depois de mudar o tema lá, faça **Manual Deploy** do Keycloak aqui (um push no front não publica o Keycloak).
3. O realm (`keycloak/realm-caminho-remoto.json`) só é importado na primeira partida, com os endereços
   de `ENDERECO_DO_SITE` e `ENDERECO_DE_RETORNO_DO_LOGIN`. Depois disso, mudanças no realm são feitas no
   console do Keycloak (`/admin`, usuário `admin`, senha na variável `KC_BOOTSTRAP_ADMIN_PASSWORD`, em
   **Environment** do serviço no Render: não é `admin`, que é só a senha desta máquina).

### Na Vercel (front)

| Variável | Valor |
| --- | --- |
| `API_URL` | `https://caminho-remoto-api.onrender.com` (só o servidor do site usa) |
| `NEXT_PUBLIC_API_URL` | `/api` |
| `NEXT_PUBLIC_SITE_URL` | `https://caminho-remoto.vercel.app` |
| `NEXT_PUBLIC_CONTA_DE_LOGIN_URL` | `https://caminho-remoto-keycloak.onrender.com/realms/caminho-remoto/account` |

As variáveis `NEXT_PUBLIC_` entram no site na hora do build: depois de mudar, publique de novo.

### Cuidados do plano gratuito

- A API e o Keycloak dormem depois de 15 minutos sem visitas. A API leva cerca de 1 minuto para
  acordar, e o Keycloak também. Nesse tempo, as vagas podem não carregar e o login demora.
- Ao acordar, a API usa as vagas guardadas no banco (só busca no Jooble a cada semana e meia). As sessões
  ficam na memória: quando a API dorme, quem estava logado precisa entrar de novo (a conta
  continua no Keycloak).
- **O Postgres gratuito do Render vence 30 dias depois de criado** (e é apagado 14 dias depois disso,
  com as contas, as fotos de perfil e as vagas guardadas). Antes do vencimento, troque para um plano pago ou
  para outro banco Postgres. Se o banco sumir, a API continua subindo e mostrando as vagas (de novo buscadas a
  cada partida, só na memória); só a foto deixa de funcionar.
- A API e o Keycloak publicam sozinhos a cada push na `main`. Cada publicação reinicia o serviço, e
  quem estiver no meio do login nesse momento cai de volta no início (a sessão e o código do login
  ficam na memória). Para publicar sem push (por exemplo, depois de mudar o tema no front), use
  **Manual Deploy**.
- O health check do Render chama `/vagas` a cada poucos segundos e às vezes corta a resposta no meio.
  Isso aparece no log como aviso `Connection reset by peer` e não é erro da API.

## Testes

```bash
./mvnw test
```

Os testes não precisam do Keycloak, de internet nem de banco instalado: eles simulam a pessoa logada, trocam o
Jooble por um falso e usam um H2 na memória. Eles nunca chamam o Jooble de verdade (`jooble.chave` vazia nos
testes), para não gastar o limite diário da chave.

**Decisão em aberto:** o banco de dados definitivo. Hoje as contas ficam no Keycloak, e as fotos de perfil e as
vagas guardadas no Postgres gratuito do Render (o mesmo do Keycloak).
