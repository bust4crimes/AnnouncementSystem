@echo off
rem Builds (if needed) and starts the Announcement Server.
rem Optional argument: port number, e.g.  run_server.bat 8080
setlocal
cd /d "%~dp0"

if not exist "Server\out\com\announcement\server\app\ServerMain.class" call "%~dp0build_all.bat"

cd /d "%~dp0Server"
java -cp out com.announcement.server.app.ServerMain %*
