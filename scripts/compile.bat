@echo off
rem ==========================================================================
rem  公共编译脚本（自动定位完整 JDK，避开 Oracle javapath 仅有 java 的坑）
rem  用法: call scripts\compile.bat [main|test]
rem  成功后向调用方导出 JAVA_CMD / JAVAC_CMD / JAR_CMD
rem ==========================================================================
setlocal EnableExtensions

set "MODE=%~1"
if "%MODE%"=="" set "MODE=main"
for %%I in ("%~dp0..") do set "ROOT=%%~fI"

set "JAVAC_CMD="
rem 1. 优先 JAVA_HOME（同时校验 javac 与 jar 都在）
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" if exist "%JAVA_HOME%\bin\jar.exe" set "JAVAC_CMD=%JAVA_HOME%\bin\javac.exe"

rem 2. 遍历 where javac.exe 的结果，跳过没有 jar.exe 的 Oracle javapath 转发目录
if not defined JAVAC_CMD (
    for /f "delims=" %%J in ('where javac.exe 2^>nul') do (
        if not defined JAVAC_CMD if exist "%%~dpJjar.exe" set "JAVAC_CMD=%%J"
    )
)

rem 3. 注册表 HKLM\SOFTWARE\JavaSoft\JDK 的 JavaHome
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

rem 4. 常见安装目录兜底（含 C:\Program Files\Java\latest）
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
    echo        请安装 JDK 8 或更高版本（推荐 JDK 17 / 21），并设置 JAVA_HOME 指向 JDK 安装目录。
    echo        注意：仅安装 JRE 或 PATH 中仅有 Oracle javapath 快捷方式不足以执行 jar 打包。
    exit /b 10
)

for %%I in ("%JAVAC_CMD%") do set "JDK_BIN=%%~dpI"
set "JAVAC_CMD=%JDK_BIN%javac.exe"
set "JAVA_CMD=%JDK_BIN%java.exe"
set "JAR_CMD=%JDK_BIN%jar.exe"

echo ------------------------------------------------------------
echo  作者：张子涵 ^| JAVA 程序设计期末课程设计 - 学生管理系统
echo  正在使用 JDK 编译源码（保证每次运行都是最新代码）...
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
    set "JAVAC_CMD=%JAVAC_CMD%"
    set "JAR_CMD=%JAR_CMD%"
)
exit /b 0
