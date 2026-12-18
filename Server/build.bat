@echo off
rem Builds the Server application with the standard JDK.
setlocal
cd /d "%~dp0"

if exist out rmdir /s /q out
mkdir out

dir /s /b *.java > sources.txt
javac -d out @sources.txt
if errorlevel 1 goto fail

del sources.txt
echo.
echo Server build OK. Class files are in Server\out
exit /b 0

:fail
del sources.txt
echo.
echo Server build FAILED.
exit /b 1
