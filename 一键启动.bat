@echo off
chcp 65001 >nul
setlocal
title 学生管理系统 - 一键启动（作者：张子涵）
cd /d "%~dp0"

echo ================================================================
echo    学生管理系统 Student Management System
echo    作者：张子涵    JAVA 程序设计期末课程设计
echo    参考课题：https://www.cnblogs.com/kawajiang/p/7062407.html
echo ================================================================

call "%~dp0scripts\compile.bat" main
if errorlevel 1 goto :fail

echo.
echo [启动] 正在打开登录界面...
echo        默认管理员账号：admin    密码：123456（已自动填入，可直接点登录）
echo        也可点击登录页“一键填入学生端演示账号”以学生身份登录。
echo        提示：如需启动前恢复初始48人演示数据，可执行：一键启动.bat --reset-demo
echo.

"%JAVA_CMD%" -Xmx1g -Dfile.encoding=UTF-8 -cp "%~dp0build\classes" com.zhangzihan.sms.StudentManagementApp --data-dir "%~dp0data" %*
set "RC=%errorlevel%"
if not "%RC%"=="0" goto :fail

echo.
echo [结束] 学生管理系统已正常退出，3 秒后自动关闭本窗口...
ping -n 4 127.0.0.1 >nul 2>&1
exit /b 0

:fail
echo.
echo [提示] 程序异常退出或未正常启动，错误码=%errorlevel%。
pause
exit /b 1
