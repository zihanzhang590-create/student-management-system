@echo off
setlocal
title 学生管理系统 - 一键全量自检（作者：张子涵）
cd /d "%~dp0"

echo ================================================================
echo    学生管理系统 - 25 项自动化自检 + 10 万数据压力测试
echo    作者：张子涵
echo    自检在独立目录 build\self-test-work 中运行，不影响正式 data 数据
echo ================================================================

call "%~dp0scripts\compile.bat" test
if errorlevel 1 goto :fail

echo.
echo [运行自检] 预计耗时 15~30 秒，请稍候...
echo.
if not exist "%~dp0build\self-test-work" mkdir "%~dp0build\self-test-work"

"%JAVA_CMD%" -Xmx2g -Dfile.encoding=UTF-8 -Dstdout.encoding=GBK -Dstderr.encoding=GBK -Dapp.output.dir="%~dp0build\self-test-work\output" -cp "%~dp0build\classes;%~dp0build\test-classes" com.zhangzihan.sms.test.SelfTestMain "%~dp0build\self-test-work"
if errorlevel 1 goto :fail

echo.
echo ================================================================
echo    恭喜！25 项自检全部通过！
echo    自检报告：build\self-test-work\self-test-report.txt
echo    界面截图：build\self-test-work\screenshots\
echo ================================================================
echo 正在为您打开自检报告与截图目录...
start "" notepad.exe "%~dp0build\self-test-work\self-test-report.txt"
start "" explorer.exe "%~dp0build\self-test-work\screenshots"
pause
exit /b 0

:fail
echo.
echo [失败] 自检未全部通过或编译失败，请查看上方输出详情。
pause
exit /b 1
