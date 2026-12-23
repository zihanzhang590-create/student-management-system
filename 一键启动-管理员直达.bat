@echo off
setlocal
title 学生管理系统 - 管理员直达演示（作者：张子涵）
cd /d "%~dp0"

echo ================================================================
echo    学生管理系统 - 管理员一键直达（自动登录进入后台主界面）
echo    作者：张子涵
echo ================================================================

call "%~dp0scripts\compile.bat" main
if errorlevel 1 goto :fail

echo [启动] 正在自动以管理员 admin 身份登录...
"%JAVA_CMD%" -Xmx1g -Dfile.encoding=UTF-8 -Dstdout.encoding=GBK -Dstderr.encoding=GBK -Dsun.stdout.encoding=GBK -Dsun.stderr.encoding=GBK -cp "%~dp0build\classes" com.zhangzihan.sms.StudentManagementApp --data-dir "%~dp0data" --auto-login admin %*
set "RC=%errorlevel%"
if not "%RC%"=="0" goto :fail

echo [结束] 系统已正常退出。按任意键关闭本窗口...
pause >nul
exit /b 0

:fail
set "RC=%errorlevel%"
echo [错误] 启动异常，错误码=%RC%。
pause
exit /b 1
