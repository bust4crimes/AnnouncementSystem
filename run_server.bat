@echo off
rem Builds (if needed) and starts the Announcement Server.
rem Optional argument: port number, e.g.  run_server.bat 8080

rem Keep environment and folder changes local to this script.
setlocal

rem Move to the main project folder where this batch file lives.
cd /d "%~dp0"

rem Compile the project only if ServerMain.class has not been built yet.
if not exist "Server\out\com\announcement\server\app\ServerMain.class" call "%~dp0build_all.bat"

rem Switch into the Server folder so relative paths like announcements/ stay in place.
cd /d "%~dp0Server"

rem Start the server and pass along any optional arguments (like a custom port).
java -cp out com.announcement.server.app.ServerMain %*