@echo off
rem ==========================================================================
rem  Common compile script (locates full JDK with javac.exe and jar.exe)
rem  Usage: call scripts\compile.bat [main|test]
rem  Exports JAVA_CMD / JAVAW_CMD / JAVAC_CMD / JAR_CMD on success
rem  NOTE: Saved as GBK (CP936). Do NOT add chcp 65001 here.
rem ==========================================================================
setlocal EnableExtensions

set "MODE=%~1"
if "%MODE%"=="" set "MODE=main"
for %%I in ("%~dp0..") do set "ROOT=%%~fI"

set "JAVAC_CMD="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" if exist "%JAVA_HOME%\bin\jar.exe" set "JAVAC_CMD=%JAVA_HOME%\bin\javac.exe"

if not defined JAVAC_CMD (
    for /f "delims=" %%J in ('where javac.exe 2^>nul') do (
        if not defined JAVAC_CMD if exist "%%~dpJjar.exe" set "JAVAC_CMD=%%J"
    )
)

if not defined JAVAC_CMD (
    for /f "tokens=2,*" %%A in ('reg query "HKLM\SOFTWARE\JavaSoft\JDK" /v JavaHome 2^>nul ^| findstr /i "JavaHome"') do (
        if not defined JAVAC_CMD if exist "%%B\bin\javac.exe" if exist "%%B\bin\jar.exe" set "JAVAC_CMD=%%B\bin\javac.exe"
    )
)
if not defined JAVAC_CMD (
    for /f "tokens=2,*" %%A in ('reg query "HKLM\SOFTWARE\JavaSoft\Java Development Kit" /v JavaHome 2^>nul ^| findstr /i "JavaHome"') do (
        if not defined JAVAC_CMD if exist "%%B\bin\javac.exe" if exist "%%B\bin\jar.exe" set "JAVAC_CMD=%%B\bin\javac.exe"
    )
)

if not defined JAVAC_CMD (
    for /d %%D in ("C:\Program Files\Java\jdk*" "C:\Program Files\Eclipse Adoptium\jdk*" "C:\Program Files\Microsoft\jdk*" "C:\Program Files\Zulu\zulu*" "C:\Program Files\Amazon Corretto\jdk*" "D:\Program Files\Java\jdk*" "D:\Java\jdk*") do (
        if not defined JAVAC_CMD if exist "%%D\bin\javac.exe" if exist "%%D\bin\jar.exe" set "JAVAC_CMD=%%D\bin\javac.exe"
    )
)
if not defined JAVAC_CMD (
    for %%D in ("C:\Program Files\Java\latest" "C:\Program Files\Java\default") do (
        if not defined JAVAC_CMD if exist "%%~D\bin\javac.exe" if exist "%%~D\bin\jar.exe" set "JAVAC_CMD=%%~D\bin\javac.exe"
    )
)

if not defined JAVAC_CMD (
    echo [错误] 未找到完整 JDK（需要同时包含 javac.exe 与 jar.exe）！
    echo        请确认已安装 JDK 8 或以上版本（推荐 JDK 17/21），并正确配置 JAVA_HOME。
    echo        仅安装 JRE 或只有 Oracle javapath 快捷方式无法执行 jar 打包。
    exit /b 10
)

for %%I in ("%JAVAC_CMD%") do set "JDK_BIN=%%~dpI"
set "JAVAC_CMD=%JDK_BIN%javac.exe"
set "JAVA_CMD=%JDK_BIN%java.exe"
set "JAVAW_CMD=%JDK_BIN%javaw.exe"
set "JAR_CMD=%JDK_BIN%jar.exe"
if not exist "%ROOT%\build" mkdir "%ROOT%\build"
>"%ROOT%\build\jdk-bin.txt" echo %JDK_BIN%

echo ------------------------------------------------------------
echo  作者：张子涵 ^| JAVA 程序设计期末课程设计 - 学生管理系统
echo  正在检查并编译最新源码...
echo  JDK 目录  : %JDK_BIN%
"%JAVAC_CMD%" -version
echo ------------------------------------------------------------

set "RELFLAGS=-source 8 -target 8 -Xlint:-options"
"%JAVAC_CMD%" --release 8 -version >nul 2>&1
if not errorlevel 1 set "RELFLAGS=--release 8 -Xlint:-options"

if not exist "%ROOT%\build\classes" mkdir "%ROOT%\build\classes"
if not exist "%ROOT%\build\test-classes" mkdir "%ROOT%\build\test-classes"

"%JAVAC_CMD%" %RELFLAGS% -encoding UTF-8 -d "%ROOT%\build\classes" -sourcepath "%ROOT%\src\main\java" "%ROOT%\src\main\java\com\zhangzihan\sms\StudentManagementApp.java"
if errorlevel 1 (
    echo [错误] 主程序编译失败，请查看上方 javac 报错信息。
    exit /b 20
)
echo [成功] 主程序编译完成 -^> %ROOT%\build\classes

if /i "%MODE%"=="test" (
    "%JAVAC_CMD%" %RELFLAGS% -encoding UTF-8 -cp "%ROOT%\build\classes" -sourcepath "%ROOT%\src\test\java" -d "%ROOT%\build\test-classes" "%ROOT%\src\test\java\com\zhangzihan\sms\test\SelfTestMain.java"
    if errorlevel 1 (
        echo [错误] 自检程序编译失败。
        exit /b 21
    )
    echo [成功] 自检程序编译完成 -^> %ROOT%\build\test-classes
)

endlocal & (
    set "JAVA_CMD=%JAVA_CMD%"
    set "JAVAW_CMD=%JAVAW_CMD%"
    set "JAVAC_CMD=%JAVAC_CMD%"
    set "JAR_CMD=%JAR_CMD%"
)
exit /b 0
