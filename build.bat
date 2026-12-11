@echo off
REM Build and run the University ERP (Windows).
REM Needs Java 17+ and the jars listed in README.md inside .\lib
cd /d "%~dp0"

if not exist lib\*.jar (
  echo No jars found in .\lib. See README.md, step 3.
  exit /b 1
)
if not exist db_config.properties (
  echo Missing db_config.properties. Copy db_config.properties.example and fill it in.
  exit /b 1
)

if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac -d out -cp "lib/*" @sources.txt || exit /b 1
del sources.txt
copy src\Frontend\background.png out\ >nul
echo Build OK. Starting...
java -cp "out;lib/*" Frontend.Main
