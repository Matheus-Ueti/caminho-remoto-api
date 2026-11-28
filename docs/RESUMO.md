# Caminho Remoto — Resumo do projeto (API)

Atualizado em 27/11/2026. Este arquivo complementa o `README.md` e o `CONTEXTO.md`.
Repositório da API: `Matheus-Ueti/caminho-remoto-api`. Repositório do front: `Matheus-Ueti/caminho-remoto`.

## 1. O que é

O Caminho Remoto é uma plataforma brasileira que reúne vagas de emprego home office e cursos de qualificação para essas vagas, com um programa de afiliados que divulga os cursos.

O público são brasileiros em busca do primeiro emprego ou de recolocação, que querem trabalhar de casa. Muitos chegam pelo celular, vindos de vídeos do YouTube Shorts.

O ciclo do produto: a pessoa vê uma vaga remota, descobre o que estudar, faz o curso e recebe certificado, e então se candidata à vaga.

## 2. As três peças do sistema

| Peça | Tecnologia | Porta | Repositório |
| --- | --- | --- | --- |
| Front (site) | Next.js 16, React 19, TypeScript | 3000 | `Matheus-Ueti/caminho-remoto` |
| API (backend) | Java 21, Spring Boot 4.1 | 8080 | `Matheus-Ueti/caminho-remoto-api` |
| Login | Keycloak 26 (programa pronto) | 8180 | sem repositório próprio (a configuração fica neste repositório) |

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
- Atualiza ao subir e a cada 6 horas, e guarda em memória.
- Se o Jooble falhar, mantém as vagas anteriores.
- Vaga sem empresa aparece como "Empresa não informada".

### Rotas públicas

| Rota | O que faz |
| --- | --- |
| `GET /vagas` | Lista as vagas. Aceita `?busca=` para filtrar pelo título |
| `GET /vagas/{id}` | Detalhe de uma vaga |

### Segurança

- A rota `/error` foi liberada, para que erros reais não apareçam como "401".
- O login é feito pelo Keycloak (porta 8180). A configuração dele fica neste repositório, na pasta `keycloak`.

## 4. Configuração

- A chave do Jooble fica na variável de ambiente `JOOBLE_API_KEY`. Ela não vai para o GitHub.
- Com o antivírus Avast, a API precisa subir com a opção `-Djavax.net.ssl.trustStoreType=Windows-ROOT`.

## 5. Como rodar

1. `CaminhoRemotoAPI\keycloak\iniciar-keycloak.cmd` (porta 8180).
2. Na pasta da API (porta 8080):
   ```
   ./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Djavax.net.ssl.trustStoreType=Windows-ROOT"
   ```
3. Na pasta do front (porta 3000):
   ```
   npm run dev
   ```

## 6. Limitações atuais

- As vagas ficam em memória: ao reiniciar a API, são buscadas de novo.
- As vagas do Jooble não trazem competências, então a ligação entre vaga e curso ainda não existe de verdade.
- O programa de afiliados ainda não está na API: hoje ele vive no front, com dados em memória.
- Não há pagamento real nem saque.

## 7. Decisões em aberto

- Afiliados na API (próximo passo): onde guardar os dados (memória ou banco H2) e como reconhecer o afiliado (login do Keycloak ou cookie).
- Banco de dados definitivo.
- Percentuais de comissão, prazo de atribuição e regras de saque.
- Meio de pagamento, hospedagem e servidor de e-mail.
- Profissões do MVP e nome final do projeto.
- Como ligar cada vaga a um curso.

## 8. O que o front espera da API

- O front lista as vagas em `/vagas` (20 por página), mostra 6 na Home e usa a busca pelo título.
- A página da vaga leva o usuário ao anúncio original, em site parceiro.
- Regras de conteúdo do projeto: textos em português do Brasil, linguagem simples e nada que prometa emprego, salário, aprovação ou ganho financeiro.

## 9. Próximos passos sugeridos

1. Decidir onde guardar os dados dos afiliados e como identificá-los.
2. Levar o programa de afiliados do front para a API.
3. Escolher o banco de dados definitivo.
4. Definir comissão, prazo de atribuição e regras de saque.
5. Escolher meio de pagamento e hospedagem.
6. Definir como relacionar vagas e cursos.
