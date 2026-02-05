@echo off
echo Calling Maven...
call "F:\MinecraftSErver\Prerequisite4customplugin\apache-maven-3.9.12\bin\mvn.cmd" clean package -DskipTests
set BUILD_RESULT=%errorlevel%
echo.
if %BUILD_RESULT% neq 0 (
    echo Build failed with exit code %BUILD_RESULT%
) else (
    echo Build succeeded.
)
exit /b %BUILD_RESULT%
