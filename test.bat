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
set "SOURCE_LIST=build\test-sources.txt"
if exist "%SOURCE_LIST%" del "%SOURCE_LIST%"

rem Convert Windows backslashes to forward slashes for javac argument-file parsing.
for /r src %%f in (*.java) do (
  set "SOURCE_FILE=%%f"
  set "SOURCE_FILE=!SOURCE_FILE:\=/!"
  >>"%SOURCE_LIST%" echo "!SOURCE_FILE!"
)
for /r tests %%f in (*.java) do (
  set "SOURCE_FILE=%%f"
  set "SOURCE_FILE=!SOURCE_FILE:\=/!"
  >>"%SOURCE_LIST%" echo "!SOURCE_FILE!"
)

javac --release 17 -encoding UTF-8 -d build @"%SOURCE_LIST%"
if errorlevel 1 (
  echo TEST COMPILATION FAILED.
  pause
  exit /b 1
)

echo Running automated smoke tests...
java -ea -cp build tests.PlannerSmokeTest
if errorlevel 1 (
  echo TESTS FAILED.
  pause
  exit /b 1
)
echo ALL TESTS PASSED.
endlocal
