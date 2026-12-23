@echo off
setlocal
title 学生管理系统 - 恢复初始演示数据（作者：张子涵）
cd /d "%~dp0"

echo ================================================================
echo    恢复初始 48 人演示数据（含同名“李浩然”、作者“张子涵”）
echo    原有 data 数据会自动备份到 data\backup\ 目录
echo ================================================================

call "%~dp0scripts\compile.bat" main
if errorlevel 1 goto :fail

"%JAVA_CMD%" -Dfile.encoding=UTF-8 -Dstdout.encoding=GBK -Dstderr.encoding=GBK -cp "%~dp0build\classes" com.zhangzihan.sms.StudentManagementApp --data-dir "%~dp0data" --reset-and-exit
if errorlevel 1 goto :fail

echo.
echo [完成] 数据已恢复！所有默认密码已重置为 123456。
echo        现在可以双击“一键启动.bat”开始干净的录屏演示。
pause
exit /b 0

:fail
set "RC=%errorlevel%"
echo [错误] 恢复数据失败，错误码=%RC%。
pause
exit /b 1
