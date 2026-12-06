@echo off
setlocal
cd /d "%~dp0"
call build.bat
if errorlevel 1 exit /b 1
echo Starting Exam Scheduling and Seat Allocation System...
java -jar dist\exam-scheduling-seat-allocation.jar
endlocal
