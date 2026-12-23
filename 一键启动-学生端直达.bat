@echo off
chcp 65001 >nul
setlocal
title 学生管理系统 - 学生端直达演示（作者：张子涵）
cd /d "%~dp0"

echo ================================================================
echo    学生管理系统 - 学生端一键直达（查看个人成绩与成绩柱状图）
echo    作者：张子涵
echo ================================================================

call "%~dp0scripts\compile.bat" main
if errorlevel 1 goto :fail

echo [启动] 正在自动以首名学生身份登录学生端（自动适配已有数据）...
echo        如需登录指定学号，可在后面追加参数，例如：一键启动-学生端直达.bat 2026000002
echo.

if "%~1"=="" (
    "%JAVA_CMD%" -Xmx1g -Dfile.encoding=UTF-8 -cp "%~dp0build\classes" com.zhangzihan.sms.StudentManagementApp --data-dir "%~dp0data" --auto-login first
) else (
    "%JAVA_CMD%" -Xmx1g -Dfile.encoding=UTF-8 -cp "%~dp0build\classes" com.zhangzihan.sms.StudentManagementApp --data-dir "%~dp0data" --auto-login "%~1"
)
set "RC=%errorlevel%"
if not "%RC%"=="0" goto :fail

echo [结束] 系统已正常关闭，3 秒后关闭窗口...
ping -n 4 127.0.0.1 >nul 2>&1
exit /b 0

:fail
echo [错误] 启动异常，错误码=%errorlevel%。
pause
exit /b 1
