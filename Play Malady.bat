@echo off
setlocal
cd /d "%~dp0"
set "JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
if "%JAVA%"=="java" if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" set "JAVA=C:\Program Files\Android\Android Studio\jbr\bin\java.exe"
if not exist "lwjgl3\build\libs\Malady.jar" (
  echo Building The Malady of the Oort Cloud for the first time...
  call gradlew.bat lwjgl3:dist
  if errorlevel 1 goto fail
)
"%JAVA%" -jar "lwjgl3\build\libs\Malady.jar" %*
if errorlevel 1 goto fail
exit /b 0
:fail
echo.
echo Something went wrong. Java 17 or newer is required.
pause
exit /b 1
