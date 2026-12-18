@echo off
rem Builds (if needed) and starts the Admin application.
setlocal
cd /d "%~dp0"

if not exist "Admin\out\com\announcement\admin\app\AdminMain.class" call "%~dp0build_all.bat"

cd /d "%~dp0Admin"
java -cp out com.announcement.admin.app.AdminMain
