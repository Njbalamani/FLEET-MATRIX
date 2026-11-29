@REM Maven Start Up Batch script for FleetMatrix
@echo off
setlocal
set MAVEN_PROJECTBASEDIR=%~dp0
set MAVEN_PROJECTBASEDIR=%MAVEN_PROJECTBASEDIR:~0,-1%
if "%MAVEN_USER_HOME%"=="" set MAVEN_USER_HOME=%MAVEN_PROJECTBASEDIR%\.mvn-repo
set FM_TEMP=%MAVEN_PROJECTBASEDIR%\..\.tmp
if not exist "%FM_TEMP%" mkdir "%FM_TEMP%"
if not exist "%MAVEN_USER_HOME%\repository" mkdir "%MAVEN_USER_HOME%\repository"
set TEMP=%FM_TEMP%
set TMP=%FM_TEMP%
java -Djava.io.tmpdir="%FM_TEMP%" "-Dmaven.repo.local=%MAVEN_USER_HOME%\repository" -classpath "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar" "-Dmaven.multiModuleProjectDirectory=%MAVEN_PROJECTBASEDIR%" org.apache.maven.wrapper.MavenWrapperMain %*
exit /b %ERRORLEVEL%
