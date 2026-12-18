@echo off
rem Builds (if needed) and starts the Client application.
setlocal
cd /d "%~dp0"

if not exist "Client\out\com\announcement\client\app\ClientMain.class" call "%~dp0build_all.bat"

cd /d "%~dp0Client"
java -cp out com.announcement.client.app.ClientMain
