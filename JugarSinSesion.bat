@echo off
REM Abre el tablero 3D sin iniciar sesion (modo invitado, sin base de datos).
REM Uso: JugarSinSesion.bat            -> partida 1vs1
REM      JugarSinSesion.bat personalizar -> personalizar fichas
cd /d "%~dp0"
java -cp "Chess.jar" LanzadorTablero %*
