@echo off
chcp 65001 >nul
setlocal
rem ============================================================
rem  迭代三 · 成员3 演示启动器（双击即可）
rem  选 JDK 顺序：工作区 _tools 的 JDK 17 -> JAVA_HOME -> PATH。
rem  首次运行自动导入演示数据；加 --reset 可清库重来。
rem ============================================================
cd /d "%~dp0..\迭代一-成员1\code\green-campus" || (echo [ERROR] 找不到工程目录 & pause & exit /b 1)

set "JAVA="
if exist "%~dp0..\..\_tools\jdk17\jdk-17.0.13+11\bin\java.exe" set "JAVA=%~dp0..\..\_tools\jdk17\jdk-17.0.13+11\bin\java.exe"
if not defined JAVA if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
if not defined JAVA for %%j in (java.exe) do if not "%%~$PATH:j"=="" set "JAVA=%%~$PATH:j"
if not defined JAVA (
    echo [ERROR] 未找到 Java，请安装 JDK 17+ 或设置 JAVA_HOME。
    pause
    exit /b 1
)

if not exist "target\green-campus-1.0.0.jar" (
    echo [ERROR] 缺少 target\green-campus-1.0.0.jar，请先构建：
    echo     cd 迭代一-成员1\code\green-campus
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

echo JDK   : %JAVA%
echo 演示库: data\ui-demo.db
echo 账号  : admin / Admin@123    zhangsan / Student@123
"%JAVA%" -Dfile.encoding=UTF-8 "-Ddb.url=jdbc:sqlite:data/ui-demo.db" %SEEDARG% -cp "target\green-campus-1.0.0.jar" edu.campus.recycle.ui.MainApp %APPARGS%
endlocal
