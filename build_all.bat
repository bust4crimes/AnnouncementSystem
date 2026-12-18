@echo off
rem Builds Server, Admin and Client with the standard JDK (no Maven/Gradle).
setlocal
cd /d "%~dp0"

call "%~dp0Server\build.bat"
if errorlevel 1 exit /b 1

call "%~dp0Admin\build.bat"
if errorlevel 1 exit /b 1

call "%~dp0Client\build.bat"
if errorlevel 1 exit /b 1

echo.
echo All applications built successfully.
exit /b 0
