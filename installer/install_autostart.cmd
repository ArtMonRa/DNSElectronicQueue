@echo off
set APP="AMR-DNS-EQ"
set EXE="%ProgramFiles%\AMR-DNS-EQ\bin\AMR-DNS-EQ.exe"

schtasks /Create /F /SC ONLOGON /TN %APP% /TR %EXE% /RL HIGHEST
echo Autostart task created
pause