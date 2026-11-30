@echo off
setlocal EnableExtensions
rem ============================================================
rem  Iteration 3 / member 3 demo launcher (double-click).
rem  ASCII-only on purpose: avoids codepage problems on Chinese
rem  Windows consoles. Project and JDK are discovered by glob,
rem  so no non-ASCII path is hard-coded here.
rem ============================================================

set "PROJ="
for /d %%d in ("%~dp0..\*") do if exist "%%d\code\green-campus\pom.xml" set "PROJ=%%d\code\green-campus"
if not defined PROJ (
    echo [ERROR] project folder not found next to this script.
    pause
    exit /b 1
)
cd /d "%PROJ%"
if errorlevel 1 (
    echo [ERROR] cannot enter %PROJ%
    pause
    exit /b 1
)

set "JAVA="
for /d %%j in ("%~dp0..\..\_tools\jdk17\*") do if exist "%%j\bin\java.exe" set "JAVA=%%j\bin\java.exe"
if not defined JAVA if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
if not defined JAVA for %%j in (java.exe) do if not "%%~$PATH:j"=="" set "JAVA=%%~$PATH:j"
if not defined JAVA (
    echo [ERROR] no Java found. Install JDK 17+ or set JAVA_HOME.
    pause
    exit /b 1
)

if not exist "target\green-campus-1.0.0.jar" (
    echo [ERROR] target\green-campus-1.0.0.jar not found. Build first:
    echo     mvn -Pcoverage clean verify
    pause
    exit /b 1
)

set "SEEDARG="
if not exist "data\ui-demo.db" set "SEEDARG=-Dapp.seed.on.start=true"
set "APPARGS="
if /I "%~1"=="--reset" (
    set "SEEDARG=-Dapp.seed.on.start=true"
    set "APPARGS=--reset-db"
)

echo Java : %JAVA%
echo DB   : data\ui-demo.db
echo Login: admin / Admin@123   zhangsan / Student@123
echo.
if not exist "data\tmp" mkdir "data\tmp" >nul 2>&1
"%JAVA%" -Dfile.encoding=UTF-8 "-Djava.io.tmpdir=%CD%\data\tmp" "-Ddb.url=jdbc:sqlite:data/ui-demo.db" %SEEDARG% -cp "target\green-campus-1.0.0.jar" edu.campus.recycle.ui.MainApp %APPARGS%
if errorlevel 1 (
    echo.
    echo [ERROR] Java exited with code %errorlevel%.
    pause
)
endlocal
