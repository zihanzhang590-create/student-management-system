@echo off
chcp 65001 >nul
setlocal
title 学生管理系统 - 管理员直达演示（作者：张子涵）
cd /d "%~dp0"

echo ================================================================
echo    学生管理系统 - 管理员一键直达（跳过手输密码，便于录屏）
echo    作者：张子涵
echo ================================================================

call "%~dp0scripts\compile.bat" main
if errorlevel 1 goto :fail

echo [启动] 自动以管理员 admin 身份登录并进入后台主界面...
echo.
"%JAVA_CMD%" -Xmx1g -Dfile.encoding=UTF-8 -cp "%~dp0build\classes" com.zhangzihan.sms.StudentManagementApp --data-dir "%~dp0data" --auto-login admin %*
set "RC=%errorlevel%"
if not "%RC%"=="0" goto :fail

echo [结束] 系统已正常关闭，3 秒后关闭窗口...
ping -n 4 127.0.0.1 >nul 2>&1
exit /b 0

:fail
echo [错误] 启动异常，错误码=%errorlevel%。
pause
exit /b 1
