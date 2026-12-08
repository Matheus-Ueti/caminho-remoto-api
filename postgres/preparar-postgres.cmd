@echo off
rem Prepara o PostgreSQL desta máquina, uma vez só. Não precisa ser administrador do Windows.
rem Antes, baixe o zip do PostgreSQL 17 para Windows (www.enterprisedb.com/download-postgresql-binaries)
rem e extraia em ..\..\postgres, para ficar ..\..\postgres\pgsql\bin\postgres.exe.
rem
rem O que ele faz:
rem   1. sorteia duas senhas: a do administrador do banco (usuário postgres) e a do Keycloak e da API (keycloak);
rem   2. cria o banco em ..\..\postgres\dados, que só aceita conexões do próprio computador e sempre pede senha;
rem   3. guarda as senhas em ..\..\postgres\acesso.txt (fora do Git) e no arquivo pgpass do Windows;
rem   4. liga o banco e cria o usuário e o banco "keycloak", com os nomes do Render (criar-banco.sql);
rem   5. cadastra o servidor no pgAdmin, que passa a entrar sem pedir senha.

setlocal
for %%i in ("%~dp0..\..\postgres") do set "PASTA_DO_POSTGRES=%%~fi"
set "PG=%PASTA_DO_POSTGRES%\pgsql\bin"
set "DADOS=%PASTA_DO_POSTGRES%\dados"
set "PGADMIN=%PASTA_DO_POSTGRES%\pgsql\pgAdmin 4"

if not exist "%PG%\postgres.exe" (
  echo PostgreSQL nao encontrado em %PASTA_DO_POSTGRES%\pgsql. Veja o README da API, "Banco de dados".
  exit /b 1
)
if exist "%DADOS%\PG_VERSION" (
  echo O banco ja foi preparado em %DADOS%.
  exit /b 0
)

rem 1. Senhas sorteadas pelo gerador seguro do Windows, só com letras e números.
call :sortear_senha SENHA_ADMIN
call :sortear_senha SENHA_DO_BANCO
if not defined SENHA_ADMIN exit /b 1
if not defined SENHA_DO_BANCO exit /b 1

rem 2. O banco: textos em UTF-8 e ordem alfabética do português (ICU pt-BR). Sempre com senha (scram-sha-256).
if not exist "%PASTA_DO_POSTGRES%\log" mkdir "%PASTA_DO_POSTGRES%\log"
set "ARQUIVO_DA_SENHA=%TEMP%\senha-postgres-%RANDOM%.txt"
> "%ARQUIVO_DA_SENHA%" echo %SENHA_ADMIN%
"%PG%\initdb.exe" -D "%DADOS%" -U postgres --pwfile="%ARQUIVO_DA_SENHA%" --auth=scram-sha-256 --encoding=UTF8 --locale=C --locale-provider=icu --icu-locale=pt-BR
set ERRO=%ERRORLEVEL%
del "%ARQUIVO_DA_SENHA%"
if not "%ERRO%"=="0" exit /b 1

rem 3. O arquivo de acesso, com os nomes de variáveis que a API usa (BANCO_*), e o pgpass do Windows.
> "%PASTA_DO_POSTGRES%\acesso.txt" (
  echo # Acesso ao PostgreSQL desta maquina. So aceita conexoes do proprio computador: localhost, porta 5432.
  echo # Criado pelo caminho-remoto-api\postgres\preparar-postgres.cmd. Fica fora do Git: nao compartilhe.
  echo # Administrador do banco: BANCO_ADMIN_USUARIO e BANCO_ADMIN_SENHA. Keycloak e API: BANCO_USUARIO e BANCO_SENHA.
  echo BANCO_HOST=localhost
  echo BANCO_PORTA=5432
  echo BANCO_NOME=keycloak
  echo BANCO_USUARIO=keycloak
  echo BANCO_SENHA=%SENHA_DO_BANCO%
  echo BANCO_ADMIN_USUARIO=postgres
  echo BANCO_ADMIN_SENHA=%SENHA_ADMIN%
)
set "PASTA_DO_PGPASS=%APPDATA%\postgresql"
if not exist "%PASTA_DO_PGPASS%" mkdir "%PASTA_DO_PGPASS%"
>> "%PASTA_DO_PGPASS%\pgpass.conf" (
  echo localhost:5432:*:postgres:%SENHA_ADMIN%
  echo localhost:5432:*:keycloak:%SENHA_DO_BANCO%
)

rem 4. Liga o banco e cria o usuário e o banco "keycloak".
call "%~dp0iniciar-postgres.cmd" || exit /b 1
set "PGPASSWORD=%SENHA_ADMIN%"
"%PG%\psql.exe" -h localhost -U postgres -d postgres -v ON_ERROR_STOP=1 -v senha_do_banco=%SENHA_DO_BANCO% -f "%~dp0criar-banco.sql"
if errorlevel 1 exit /b 1
set PGPASSWORD=

rem 5. O servidor no pgAdmin (modo computador, de uma pessoa só), entrando com o pgpass.
set "PGPASS_NO_JSON=%PASTA_DO_PGPASS:\=\\%\\pgpass.conf"
set "SERVIDORES=%TEMP%\servidores-pgadmin-%RANDOM%.json"
> "%SERVIDORES%" echo {"Servers": {"1": {"Name": "Caminho Remoto (local)", "Group": "Servers", "Host": "localhost", "Port": 5432, "MaintenanceDB": "keycloak", "Username": "postgres", "SSLMode": "prefer", "PassFile": "%PGPASS_NO_JSON%"}}}
set "PATH=%PG%;%PATH%"
"%PGADMIN%\python\python.exe" "%PGADMIN%\web\setup.py" setup-db
"%PGADMIN%\python\python.exe" "%PGADMIN%\web\setup.py" load-servers "%SERVIDORES%"
del "%SERVIDORES%"

echo.
echo Pronto. O PostgreSQL esta ligado na porta 5432, so para este computador.
echo Usuarios e senhas: %PASTA_DO_POSTGRES%\acesso.txt
echo Para ver o banco: postgres\abrir-pgadmin.cmd
exit /b 0

:sortear_senha
for /f %%s in ('powershell -NoProfile -Command "$b = New-Object byte[] 24; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b) -replace '[^A-Za-z0-9]',''"') do set "%1=%%s"
exit /b 0
