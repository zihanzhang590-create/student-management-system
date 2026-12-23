@echo off
setlocal
title 学生管理系统 - 一键打包可执行 JAR（作者：张子涵）
cd /d "%~dp0"

echo ================================================================
echo    学生管理系统 - 一键打包可执行 JAR
echo    作者：张子涵
echo ================================================================

call "%~dp0scripts\compile.bat" main
if errorlevel 1 goto :fail

if not exist "%~dp0dist" mkdir "%~dp0dist"
echo [打包] 正在生成 dist\StudentManagementSystem-张子涵.jar ...
"%JAR_CMD%" cfe "%~dp0dist\StudentManagementSystem-张子涵.jar" com.zhangzihan.sms.StudentManagementApp -C "%~dp0build\classes" .
if errorlevel 1 goto :fail

echo [成功] JAR 包已生成：%~dp0dist\StudentManagementSystem-张子涵.jar
echo        以后双击“运行已打包Jar.bat”即可免编译秒开（适合录屏重拍）。
echo.
choice /c YN /n /m "是否立即启动刚打包的 JAR 验证？(Y=启动 / N=结束): "
if errorlevel 2 goto :end

set "JDK_BIN="
set /p "JDK_BIN=" < "%~dp0build\jdk-bin.txt"
start "学生管理系统" "%JDK_BIN%javaw.exe" -Dfile.encoding=UTF-8 -jar "%~dp0dist\StudentManagementSystem-张子涵.jar" --data-dir "%~dp0data"
goto :end

:fail
set "RC=%errorlevel%"
echo [错误] 打包失败，错误码=%RC%。
pause
exit /b 1

:end
pause
exit /b 0
