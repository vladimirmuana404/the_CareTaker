@echo off
setlocal
cd /d "%~dp0"

if not exist bin mkdir bin
if not exist lib\jlayer-1.0.1.jar (
    echo Missing dependency: lib\jlayer-1.0.1.jar
    exit /b 1
)
set "SOURCES_FILE=%TEMP%\caretaker-sources-%RANDOM%-%RANDOM%.txt"
for %%F in (src\*.java) do echo %%F>>"%SOURCES_FILE%"

javac -cp "lib\jlayer-1.0.1.jar" -d bin "@%SOURCES_FILE%"
set "BUILD_RESULT=%ERRORLEVEL%"
del /q "%SOURCES_FILE%"
if not "%BUILD_RESULT%"=="0" exit /b %BUILD_RESULT%

if /i "%~1"=="--build-only" exit /b 0

java -cp "bin;lib\jlayer-1.0.1.jar" Main
exit /b %ERRORLEVEL%
