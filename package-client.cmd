@echo off
setlocal
pushd "%~dp0" || exit /b 1
set "PACKAGE_TYPE=%~1"
if not defined PACKAGE_TYPE set "PACKAGE_TYPE=app-image"
call mvn -B -pl client -am -Ppackage-client "-Djpackage.type=%PACKAGE_TYPE%" clean verify
set "RESULT=%ERRORLEVEL%"
popd
exit /b %RESULT%
