@echo off
rem Builds (if needed) and starts the Client application.

rem Keep environment and folder changes local to this script.
setlocal

rem Move into the project root where this batch file lives.
cd /d "%~dp0"

rem Compile the project only if ClientMain.class has not been built yet.
if not exist "Client\out\com\announcement\client\app\ClientMain.class" call "%~dp0build_all.bat"

rem Switch into the Client folder so saved settings and relative paths stay organized.
cd /d "%~dp0Client"

rem Launch the Client desktop app.
java -cp out com.announcement.client.app.ClientMain