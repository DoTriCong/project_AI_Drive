@echo off
setlocal
cd /d "%~dp0"

where git >nul 2>nul
if errorlevel 1 (
  echo Chua cai Git. Hay tai o git-scm.com roi chay lai.
  pause
  exit /b 1
)
if not exist ".git" (
  echo Hay dat file nay trong thu muc du an cu, noi co thu muc .git
  pause
  exit /b 1
)

echo Bo data va .idea khoi Git ^(file tren may ban van con nguyen^)...
git rm -r --cached data .idea >nul 2>nul
git add .

echo.
echo ===== Danh sach thay doi se dua len =====
git status --short
echo ==========================================
echo.

git status --short | findstr /v /b /c:"D " | findstr /i /r /c:"\.env$" /c:"node_modules" /c:"\.mv\.db" >nul
if not errorlevel 1 (
  echo CANH BAO: co file nhay cam ^(.env, node_modules hoac file database^) trong danh sach tren.
  echo DUNG LAI, dung dua len. Hay gui danh sach nay cho nguoi ho tro.
  pause
  exit /b 1
)

set /p OK=Dua len GitHub bay gio? ^(y/n^): 
if /i not "%OK%"=="y" (
  echo Da huy. Chua co gi duoc gui di.
  pause
  exit /b 0
)

git commit -m "Them Docker, Render, giao dien moi, huong dan deploy"
git push
echo.
echo Xong. Hay mo repo tren GitHub de kiem tra.
pause
