@echo off
rem Builds (if needed) and starts the Admin application.

rem Keep environment and directory changes local to this script.
setlocal

rem Move into the project root where this batch file lives.
cd /d "%~dp0"

rem Compile the project only if AdminMain.class has not been built yet.
if not exist "Admin\out\com\announcement\admin\app\AdminMain.class" call "%~dp0build_all.bat"

rem Switch into the Admin folder so saved settings and relative paths stay organized.
cd /d "%~dp0Admin"

rem Launch the Admin desktop app and forward any optional arguments.
java -cp out com.announcement.admin.app.AdminMain %*