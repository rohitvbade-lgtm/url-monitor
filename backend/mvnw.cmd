@ECHO OFF
SETLOCAL ENABLEDELAYEDEXPANSION

SET MAVEN_VERSION=3.9.9
SET WRAPPER_DIR=%~dp0.mvn
SET MAVEN_DIR=%WRAPPER_DIR%\apache-maven-%MAVEN_VERSION%
SET MAVEN_ZIP=%WRAPPER_DIR%\apache-maven-%MAVEN_VERSION%-bin.zip
SET DOWNLOAD_URL=https://archive.apache.org/dist/maven/maven-3/%MAVEN_VERSION%/binaries/apache-maven-%MAVEN_VERSION%-bin.zip

IF EXIST "%MAVEN_DIR%\bin\mvn.cmd" GOTO RUN_MAVEN

IF NOT EXIST "%WRAPPER_DIR%" MKDIR "%WRAPPER_DIR%"

ECHO Downloading Apache Maven %MAVEN_VERSION%...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -Uri '%DOWNLOAD_URL%' -OutFile '%MAVEN_ZIP%'"
IF ERRORLEVEL 1 EXIT /B 1

ECHO Extracting Apache Maven %MAVEN_VERSION%...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "Expand-Archive -Path '%MAVEN_ZIP%' -DestinationPath '%WRAPPER_DIR%' -Force"
IF ERRORLEVEL 1 EXIT /B 1

DEL /Q "%MAVEN_ZIP%" >NUL 2>NUL

:RUN_MAVEN
CALL "%MAVEN_DIR%\bin\mvn.cmd" -f "%~dp0pom.xml" %*
EXIT /B %ERRORLEVEL%
