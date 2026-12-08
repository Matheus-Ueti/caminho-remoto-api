@echo off
rem Sobe a API na porta 8080 (o mesmo que ./mvnw spring-boot:run), já pronta para esta máquina:
rem - banco: com o PostgreSQL desta máquina preparado (postgres\preparar-postgres.cmd), usa ele, como no
rem   Render (perfil "postgres", com as variáveis BANCO_* do arquivo de acesso), e liga o banco se preciso.
rem   Sem ele, usa o H2 da pasta dados\;
rem - Java: o do JAVA_HOME; sem ele, o JDK 25 que o IntelliJ baixa em %USERPROFILE%\.jdks;
rem - certificados do Windows, para o antivírus Avast não barrar a busca de vagas (veja "Vagas" no README).
rem A chave do Jooble continua na variável JOOBLE_API_KEY. Sem ela, a API mostra as vagas guardadas no banco.

setlocal
if not defined JAVA_HOME if exist "%USERPROFILE%\.jdks\openjdk-25\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\.jdks\openjdk-25"

call "%~dp0postgres\ler-acesso.cmd"
if errorlevel 1 (
  echo Banco: o H2 da pasta dados. Para usar o PostgreSQL, rode postgres\preparar-postgres.cmd.
) else (
  call "%~dp0postgres\iniciar-postgres.cmd" || exit /b 1
  set SPRING_PROFILES_ACTIVE=postgres
  echo Banco: o PostgreSQL desta maquina, banco %BANCO_NOME%.
)

cd /d "%~dp0"
call "%~dp0mvnw.cmd" spring-boot:run "-Dspring-boot.run.jvmArguments=-Djavax.net.ssl.trustStoreType=Windows-ROOT"
