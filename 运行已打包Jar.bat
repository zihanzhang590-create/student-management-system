@echo off
chcp 65001 >nul
setlocal
title 学生管理系统 - 运行可执行 JAR（作者：张子涵）
cd /d "%~dp0"

if not exist "%~dp0dist\StudentManagementSystem-张子涵.jar" (
    echo [提示] 尚未找到打包好的 JAR，正在先为您自动打包...
    call "%~dp0scripts\compile.bat" main
    if errorlevel 1 goto :fail
    if not exist "%~dp0dist" mkdir "%~dp0dist"
    "%JAR_CMD%" cfe "%~dp0dist\StudentManagementSystem-张子涵.jar" com.zhangzihan.sms.StudentManagementApp -C "%~dp0build\classes" .
    if errorlevel 1 goto :fail
)

echo [启动] 正在免编译运行 dist\StudentManagementSystem-张子涵.jar ...
start "学生管理系统" "%JAVA_CMD%" -Xmx1g -Dfile.encoding=UTF-8 -jar "%~dp0dist\StudentManagementSystem-张子涵.jar" --data-dir "%~dp0data" %*
exit /b 0

:fail
echo [错误] 操作失败，请查看上方输出。
pause
exit /b 1
