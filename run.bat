@echo off
cd /d "%~dp0"
if exist out rmdir /s /q out
dir /s /b src\*.java > sources.txt
rem Use the source encoding for Swing labels and messages on every platform.
javac -encoding UTF-8 --release 17 -d out -cp lib\flatlaf-3.8.jar @sources.txt
set status=%errorlevel%
del sources.txt
if not %status%==0 exit /b %status%
java -cp "out;lib\flatlaf-3.8.jar" equipmentdesk.Main
