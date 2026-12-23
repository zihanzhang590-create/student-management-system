@echo off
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
echo [启动] 正在打开登录界面...（首次编译后启动约需几秒，请稍候）
echo        管理员账号：admin    密码：123456（登录框已预填，直接点登录）
echo        也可点登录页按钮一键填入学生端演示账号。
echo        提示：如需恢复初始 48 人演示数据，双击“恢复初始演示数据.bat”。
echo        提示：系统运行期间请勿关闭本黑色窗口；关闭软件后窗口才会退出。
echo.

"%JAVA_CMD%" -Xmx1g -Dfile.encoding=UTF-8 -Dstdout.encoding=GBK -Dstderr.encoding=GBK -Dsun.stdout.encoding=GBK -Dsun.stderr.encoding=GBK -cp "%~dp0build\classes" com.zhangzihan.sms.StudentManagementApp --data-dir "%~dp0data" %*
set "RC=%errorlevel%"
if not "%RC%"=="0" goto :fail

echo.
echo [结束] 学生管理系统已正常退出。按任意键关闭本窗口...
pause >nul
exit /b 0

:fail
set "RC=%errorlevel%"
echo.
echo [提示] 启动未成功完成，错误码=%RC%。上方如有红色或异常信息可拍照反馈。
pause
exit /b 1
