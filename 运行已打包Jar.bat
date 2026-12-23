@echo off
setlocal
title 学生管理系统 - 运行可执行 JAR（作者：张子涵）
cd /d "%~dp0"

echo ================================================================
echo    运行已打包好的 JAR（免编译秒开，作者：张子涵）
echo ================================================================

if not exist "%~dp0dist\StudentManagementSystem-张子涵.jar" (
    echo [提示] 尚未找到已打包 JAR，正在自动编译并打包...
    call "%~dp0scripts\compile.bat" main
    if errorlevel 1 goto :fail
    if not exist "%~dp0dist" mkdir "%~dp0dist"
    "%JAR_CMD%" cfe "%~dp0dist\StudentManagementSystem-张子涵.jar" com.zhangzihan.sms.StudentManagementApp -C "%~dp0build\classes" .
    if errorlevel 1 goto :fail
)

set "JDK_BIN="
if exist "%~dp0build\jdk-bin.txt" set /p "JDK_BIN=" < "%~dp0build\jdk-bin.txt"
if not defined JDK_BIN (
    call "%~dp0scripts\compile.bat" main
    if errorlevel 1 goto :fail
)
if not exist "%JDK_BIN%javaw.exe" (
    call "%~dp0scripts\compile.bat" main
    if errorlevel 1 goto :fail
    set /p "JDK_BIN=" < "%~dp0build\jdk-bin.txt"
)

echo [启动] 正在启动 dist\StudentManagementSystem-张子涵.jar ...
start "学生管理系统" "%JDK_BIN%javaw.exe" -Xmx1g -Dfile.encoding=UTF-8 -jar "%~dp0dist\StudentManagementSystem-张子涵.jar" --data-dir "%~dp0data" %*

echo.
echo 登录窗口即将弹出（默认 admin / 123456）。
echo 按任意键可关闭本提示窗口，不影响正在运行的学生管理系统。
pause
exit /b 0

:fail
set "RC=%errorlevel%"
echo [错误] 启动失败，错误码=%RC%。
pause
exit /b 1
