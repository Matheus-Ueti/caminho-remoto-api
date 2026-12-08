@echo off
rem Liga o banco, se preciso, e abre o pgAdmin 4, o programa para ver e mexer no banco.
rem O servidor "Caminho Remoto (local)" já vem cadastrado e entra sem pedir senha (arquivo pgpass).

setlocal
call "%~dp0iniciar-postgres.cmd" || exit /b 1
call "%~dp0ler-acesso.cmd"
start "" "%PASTA_DO_POSTGRES%\pgsql\pgAdmin 4\runtime\pgAdmin4.exe"
