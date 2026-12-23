@echo off
chcp 65001 >nul
setlocal
title 学生管理系统 - 一键打包可执行 JAR（作者：张子涵）
cd /d "%~dp0"

echo ================================================================
echo    学生管理系统 - 一键打包可执行 JAR 并启动验证
echo    作者：张子涵
echo ================================================================

call "%~dp0scripts\compile.bat" main
if errorlevel 1 goto :fail

if not exist "%~dp0dist" mkdir "%~dp0dist"
echo [打包] 正在生成 dist\StudentManagementSystem-张子涵.jar ...
"%JAR_CMD%" cfe "%~dp0dist\StudentManagementSystem-张子涵.jar" com.zhangzihan.sms.StudentManagementApp -C "%~dp0build\classes" .
if errorlevel 1 goto :fail

echo [成功] JAR 包已生成：%~dp0dist\StudentManagementSystem-张子涵.jar
echo        以后直接双击“运行已打包Jar.bat”即可免编译秒开（适合录屏多次重拍）。
echo.
choice /c YN /n /m "是否立即启动刚打包的 JAR 进行验证？(Y/N): "
if errorlevel 2 exit /b 0

"%JAVA_CMD%" -Xmx1g -Dfile.encoding=UTF-8 -jar "%~dp0dist\StudentManagementSystem-张子涵.jar" --data-dir "%~dp0data"
if errorlevel 1 goto :fail
exit /b 0

:fail
echo [错误] 打包或启动失败，错误码=%errorlevel%。
pause
exit /b 1
