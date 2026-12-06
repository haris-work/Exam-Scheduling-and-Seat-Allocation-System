@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
  echo ERROR: javac was not found. Install JDK 17 or newer and make sure its bin folder is on PATH.
  pause
  exit /b 1
)

if exist build rmdir /s /q build
mkdir build
set "SOURCE_LIST=build\sources.txt"
if exist "%SOURCE_LIST%" del "%SOURCE_LIST%"

rem javac argument files treat backslashes as escape characters.
rem Convert each absolute Windows source path to forward slashes first.
for /r src %%f in (*.java) do (
  set "SOURCE_FILE=%%f"
  set "SOURCE_FILE=!SOURCE_FILE:\=/!"
  >>"%SOURCE_LIST%" echo "!SOURCE_FILE!"
)

echo Compiling Java source files...
javac --release 17 -encoding UTF-8 -d build @"%SOURCE_LIST%"
if errorlevel 1 (
  echo.
  echo BUILD FAILED. Read the compiler messages above.
  pause
  exit /b 1
)

if not exist dist mkdir dist
if exist dist\exam-scheduling-seat-allocation.jar del dist\exam-scheduling-seat-allocation.jar
jar --create --file dist\exam-scheduling-seat-allocation.jar --main-class app.ExamSchedulerApp -C build .
if errorlevel 1 (
  echo JAR creation failed.
  pause
  exit /b 1
)

echo.
echo BUILD SUCCESSFUL.
echo JAR created at dist\exam-scheduling-seat-allocation.jar
endlocal
