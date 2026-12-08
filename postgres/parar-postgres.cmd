@echo off
rem Desliga o PostgreSQL desta máquina. O Keycloak e a API deixam de achar o banco até ele ser ligado de novo.

setlocal
call "%~dp0ler-acesso.cmd"
if errorlevel 1 (
  echo O banco ainda nao foi preparado.
  exit /b 1
)
"%PASTA_DO_POSTGRES%\pgsql\bin\pg_ctl.exe" stop -m fast -D "%PASTA_DO_POSTGRES%\dados"
