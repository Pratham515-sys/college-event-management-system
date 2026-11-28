@echo off
REM Builds and starts the College Event Management System, then open http://localhost:8080
cd /d "%~dp0"
if not exist secrets.properties (
  echo secrets.properties not found - copy secrets.properties.example to secrets.properties and set your MySQL password.
  pause
  exit /b 1
)
REM Spring Boot 3.2 supports Java 21; prefer the installed Temurin 21 when available.
for /d %%J in ("%ProgramFiles%\Eclipse Adoptium\jdk-21*") do if exist "%%~fJ\bin\java.exe" set "JAVA_HOME=%%~fJ"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
call mvn -q clean -DskipTests package || (echo Build failed & pause & exit /b 1)
echo.
echo Starting... open http://localhost:8080 in your browser (Ctrl+C to stop)
echo.
java -jar target\events-1.0.0.jar
pause
