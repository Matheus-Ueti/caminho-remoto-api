@echo off
rem Sobe o Keycloak em modo de desenvolvimento na porta 8180, com o realm do Caminho Remoto.
rem O Keycloak fica em ..\..\keycloak (fora dos repositórios), baixado de github.com/keycloak/keycloak.
rem SOMENTE DESENVOLVIMENTO: o console de administração usa usuário "admin" e senha "admin".
rem
rem Banco: com o PostgreSQL desta máquina preparado (postgres\preparar-postgres.cmd), as contas ficam nele,
rem como no Render, e este script liga o banco se preciso. Sem ele, ficam no banco próprio do Keycloak
rem (H2, em ..\..\keycloak\data\h2).

setlocal
set PASTA_DO_KEYCLOAK=%~dp0..\..\keycloak

if not exist "%PASTA_DO_KEYCLOAK%\bin\kc.bat" (
  echo Keycloak nao encontrado em %PASTA_DO_KEYCLOAK%. Veja o README da API.
  exit /b 1
)

rem Java: o do JAVA_HOME; sem ele, o JDK 25 que o IntelliJ baixa em %USERPROFILE%\.jdks (o Keycloak 26.8 pede o 25).
if not defined JAVA_HOME if exist "%USERPROFILE%\.jdks\openjdk-25\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\.jdks\openjdk-25"

call "%~dp0..\postgres\ler-acesso.cmd"
if errorlevel 1 (
  echo Banco: o H2 do proprio Keycloak. Para usar o PostgreSQL, rode postgres\preparar-postgres.cmd.
) else (
  call "%~dp0..\postgres\iniciar-postgres.cmd" || exit /b 1
  set KC_DB=postgres
  set "KC_DB_URL=jdbc:postgresql://%BANCO_HOST%:%BANCO_PORTA%/%BANCO_NOME%"
  set "KC_DB_USERNAME=%BANCO_USUARIO%"
  set "KC_DB_PASSWORD=%BANCO_SENHA%"
  echo Banco: o PostgreSQL desta maquina, banco %BANCO_NOME%.
)

if not exist "%PASTA_DO_KEYCLOAK%\data\import" mkdir "%PASTA_DO_KEYCLOAK%\data\import"
copy /Y "%~dp0realm-caminho-remoto.json" "%PASTA_DO_KEYCLOAK%\data\import\" > nul

set KC_BOOTSTRAP_ADMIN_USERNAME=admin
set KC_BOOTSTRAP_ADMIN_PASSWORD=admin

call "%PASTA_DO_KEYCLOAK%\bin\kc.bat" start-dev --http-port=8180 --import-realm
