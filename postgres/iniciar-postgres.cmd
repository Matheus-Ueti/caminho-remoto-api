@echo off
rem Liga o PostgreSQL desta máquina na porta 5432, aceitando só conexões do próprio computador.
rem Ele fica ligado em segundo plano até o parar-postgres.cmd ou até o Windows desligar.
rem O iniciar-keycloak.cmd, o iniciar-api.cmd e o abrir-pgadmin.cmd chamam este script sozinhos.

setlocal
call "%~dp0ler-acesso.cmd"
if errorlevel 1 (
  echo O banco ainda nao foi preparado. Rode postgres\preparar-postgres.cmd uma vez.
  exit /b 1
)
set "PG=%PASTA_DO_POSTGRES%\pgsql\bin"
set "DADOS=%PASTA_DO_POSTGRES%\dados"

"%PG%\pg_ctl.exe" status -D "%DADOS%" > nul 2>&1
if not errorlevel 1 (
  echo PostgreSQL ja esta ligado na porta %BANCO_PORTA%.
  exit /b 0
)

rem Numa janela escondida: assim o banco continua ligado quando este terminal fecha ou recebe Ctrl+C.
rem Espera só o pg_ctl (WaitForExit), que sai quando o banco está pronto. O "-Wait" do Start-Process
rem esperaria também o próprio banco, que nunca termina.
powershell -NoProfile -Command "$p = Start-Process -FilePath '%PG%\pg_ctl.exe' -ArgumentList 'start','-w','-D','\"%DADOS%\"','-l','\"%PASTA_DO_POSTGRES%\log\postgres.log\"' -WindowStyle Hidden -PassThru; $p.WaitForExit()"

"%PG%\pg_ctl.exe" status -D "%DADOS%" > nul 2>&1
if errorlevel 1 (
  echo Nao foi possivel ligar o PostgreSQL. Veja o log em %PASTA_DO_POSTGRES%\log\postgres.log
  exit /b 1
)
echo PostgreSQL ligado na porta %BANCO_PORTA%.
exit /b 0
