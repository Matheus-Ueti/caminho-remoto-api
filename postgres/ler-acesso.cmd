@echo off
rem Usado pelos outros scripts: acha o PostgreSQL desta máquina e lê o arquivo de acesso dele.
rem O PostgreSQL fica em ..\..\postgres (fora dos repositórios), como o Keycloak, e o arquivo de acesso
rem (acesso.txt, criado pelo preparar-postgres.cmd) tem as variáveis BANCO_*, as mesmas que a API usa.
rem Sai com erro 1 quando o banco ainda não foi preparado.

for %%i in ("%~dp0..\..\postgres") do set "PASTA_DO_POSTGRES=%%~fi"
if not exist "%PASTA_DO_POSTGRES%\acesso.txt" exit /b 1
for /f "usebackq eol=# tokens=1,* delims==" %%a in ("%PASTA_DO_POSTGRES%\acesso.txt") do set "%%a=%%b"
exit /b 0
