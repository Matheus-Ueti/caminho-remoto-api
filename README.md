# Caminho Remoto API

Backend do Caminho Remoto, em Java 21 e Spring Boot 4. Cuida de duas coisas:

- **Autenticação:** feita pelo **Keycloak** (um servidor de login pronto). A API faz a ponte entre o site e o Keycloak.
- **Vagas home office:** busca vagas do Brasil no **Jooble** e entrega ao site.

## O que precisa estar rodando

| Serviço  | Porta | Pasta                                 | Como subir                      |
| -------- | ----- | ------------------------------------- | ------------------------------- |
| Keycloak | 8180  | `../keycloak` (fora dos repositórios) | `keycloak\iniciar-keycloak.cmd` |
| API      | 8080  | esta pasta                            | `./mvnw spring-boot:run`        |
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
- As contas criadas ficam salvas no Keycloak, mesmo depois de reiniciar.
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

As duas primeiras e a de sair são criadas pelo Spring Security; só `/auth/eu` está no nosso controller.

## Vagas (Jooble)

As vagas vêm do **Jooble Brasil** (`br.jooble.org`), um site que junta vagas de vários outros.

- **Quando busca:** ao subir a API e depois a cada 6 horas.
- **O que busca:** "home office" e "trabalho remoto", 5 páginas de 30 vagas cada. As repetidas saem, e ficam
  cerca de **200 vagas**.
- **Onde guarda:** **na memória**. Somem ao reiniciar e voltam na próxima busca. Se o Jooble falhar, ficam as anteriores.
- **Empresa não informada:** aparece esse texto quando o Jooble não traz a empresa.
- **Candidatura:** acontece no site original da vaga (campo `link`).

Como configurar:

- **Chave:** precisa ser do Jooble **Brasil**. A chave do `jooble.org` (global) só traz vagas dos EUA.
  Peça em https://br.jooble.org/api/about e rode uma vez `setx JOOBLE_API_KEY "sua-chave"`, depois reabra o terminal.
- **Sem a chave:** a API sobe normalmente e `/vagas` devolve uma lista vazia.
- **Ajustes:** palavras buscadas, local, número de páginas e intervalo ficam no `application.properties`.
- **Avast:** se o log mostrar `PKIX path building failed`, suba a API assim:
  `./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Djavax.net.ssl.trustStoreType=Windows-ROOT"`

## Estrutura

```
src/main/java/br/com/caminhoremoto/api/
  config/
    SegurancaConfig.java            Regras de segurança, login com Keycloak, sair e CORS
    ResolvedorDoPedidoDeLogin.java  Liga o PKCE e a opção "?cadastro=true"
    SaidaDoKeycloak.java            Ao sair, encerra o login também no Keycloak
  autenticacao/
    AutenticacaoController.java     Rota /auth/eu
    dto/UsuarioResponse.java        O que a API devolve sobre quem está logado
  vagas/
    VagasController.java            Rotas /vagas e /vagas/{id}
    CatalogoDeVagas.java            Guarda as vagas na memória e atualiza a cada 6 horas
    Vaga.java                       Formato da vaga devolvida ao site
    jooble/ClienteJooble.java       Busca as vagas no Jooble Brasil
keycloak/
  realm-caminho-remoto.json         Configuração do Keycloak para este projeto
  iniciar-keycloak.cmd              Sobe o Keycloak na porta 8180
  Dockerfile                        Imagem do Keycloak para o Render, com o tema e o realm
  iniciar-no-render.sh              Liga o Keycloak com o endereço e a porta do Render
render.yaml                         Banco e Keycloak no Render (veja "Hospedagem")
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
| `vagas.intervalo-de-atualizacao`         | De quanto em quanto tempo busca vagas novas (`PT6H` = 6 horas)                   |
| `jooble.endereco`                        | Endereço da API do Jooble Brasil                                                 |
| `jooble.chave`                           | Chave do Jooble, lida da variável `JOOBLE_API_KEY`                               |
| `jooble.palavras-chave`                  | Palavras buscadas, separadas por vírgula                                         |
| `jooble.paginas`                         | Páginas buscadas por palavra-chave (30 vagas cada)                               |

## Hospedagem (Render)

O site publicado fica na Vercel (`https://caminho-remoto.vercel.app`). Esta API e o Keycloak rodam no
**Render**, no plano gratuito, por Docker (o Render roda Java por Docker):

| Serviço | Como foi criado | Endereço |
| --- | --- | --- |
| API (`Dockerfile`) | pelo painel | `https://caminho-remoto-api.onrender.com` |
| Keycloak (`keycloak/Dockerfile`) | pelo `render.yaml` | `https://caminho-remoto-keycloak.onrender.com` |
| Banco do Keycloak (Postgres) | pelo `render.yaml` | só dentro do Render |

**Por que o site chama a API por `/api`:** o site (`vercel.app`) e a API (`onrender.com`) são sites
diferentes, e o navegador não manda o cookie da sessão (`JSESSIONID`, `SameSite=Lax`) de um para o
outro nas chamadas do JavaScript. Por isso o navegador fala só com o site, em `/api/...`, e a Vercel
repassa para a API (o `rewrites` do `next.config.ts` do front). Para o navegador, a sessão é do próprio
site. O Keycloak devolve a pessoa para `https://caminho-remoto.vercel.app/api/login/oauth2/code/keycloak`,
que também passa pela Vercel e chega aqui.

### API

1. No Render: **New › Web Service › Public Git Repository**, com o endereço deste repositório no GitHub.
2. **Language:** Docker. **Branch:** `main`. **Region:** Virginia (a mesma da Vercel). **Instance type:** Free.
3. **Environment Variables:**
   - `JOOBLE_API_KEY`: a chave do Jooble.
   - `ENDERECO_DO_SITE`: `https://caminho-remoto.vercel.app`
   - `KEYCLOAK_ENDERECO`: `https://caminho-remoto-keycloak.onrender.com/realms/caminho-remoto`
   - `ENDERECO_DE_RETORNO_DO_LOGIN`: `https://caminho-remoto.vercel.app/api/login/oauth2/code/keycloak`
   - `COOKIE_SO_EM_HTTPS`: `true`
   - Em **Environment Groups**, ligue o grupo `caminho-remoto-login` (traz o `KEYCLOAK_CLIENT_SECRET`).
4. Confira `https://caminho-remoto-api.onrender.com/vagas`: deve devolver a lista.

### Keycloak e banco

1. No Render: **New › Blueprint**, com este repositório. O Render lê o `render.yaml` e cria o banco,
   o Keycloak e o grupo de variáveis `caminho-remoto-login`, gerando as senhas sozinho.
2. O tema das telas de login vem do repositório do front, ramo `main`, na hora do build da imagem.
   Depois de mudar o tema lá, faça **Manual Deploy** do Keycloak aqui (um push no front não publica o Keycloak).
3. O realm (`keycloak/realm-caminho-remoto.json`) só é importado na primeira partida, com os endereços
   de `ENDERECO_DO_SITE` e `ENDERECO_DE_RETORNO_DO_LOGIN`. Depois disso, mudanças no realm são feitas no
   console do Keycloak (`/admin`, usuário `admin`, senha em **Environment** do serviço no Render).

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
- Cada vez que acorda, a API busca as vagas no Jooble de novo, porque elas ficam na memória. As sessões
  também ficam na memória: quando a API dorme, quem estava logado precisa entrar de novo (a conta
  continua no Keycloak).
- **O Postgres gratuito do Render vence 30 dias depois de criado** (e é apagado 14 dias depois disso,
  com as contas). Antes do vencimento, troque para um plano pago ou para outro banco Postgres.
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

Os testes não precisam do Keycloak nem de internet: eles simulam a pessoa logada e trocam o Jooble por um falso.

**Decisão em aberto:** o banco de dados definitivo. Hoje as vagas ficam na memória e as contas ficam no Keycloak.
