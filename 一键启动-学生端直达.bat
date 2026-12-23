@echo off
setlocal
title 学生管理系统 - 学生端直达演示（作者：张子涵）
cd /d "%~dp0"

echo ================================================================
echo    学生管理系统 - 学生端一键直达（查看个人成绩与成绩柱状图）
echo    作者：张子涵
echo ================================================================

call "%~dp0scripts\compile.bat" main
if errorlevel 1 goto :fail

echo [启动] 正在自动以学生身份登录学生端...
echo        默认登录首名学生；也可指定学号：一键启动-学生端直达.bat 2026000002

if "%~1"=="" (
    "%JAVA_CMD%" -Xmx1g -Dfile.encoding=UTF-8 -Dstdout.encoding=GBK -Dstderr.encoding=GBK -Dsun.stdout.encoding=GBK -Dsun.stderr.encoding=GBK -cp "%~dp0build\classes" com.zhangzihan.sms.StudentManagementApp --data-dir "%~dp0data" --auto-login first
) else (
    "%JAVA_CMD%" -Xmx1g -Dfile.encoding=UTF-8 -Dstdout.encoding=GBK -Dstderr.encoding=GBK -Dsun.stdout.encoding=GBK -Dsun.stderr.encoding=GBK -cp "%~dp0build\classes" com.zhangzihan.sms.StudentManagementApp --data-dir "%~dp0data" --auto-login "%~1"
)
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
