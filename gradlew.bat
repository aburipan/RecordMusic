@echo off
setlocal
set APP_HOME=%~dp0
set CLASSPATH=%APP_HOME%gradle\wrapper\gradle-wrapper.jar

if not exist "%CLASSPATH%" (
    where gradle >nul 2>nul
    if %errorlevel%==0 (
        gradle %*
        exit /b %errorlevel%
    )
    echo Error: gradle-wrapper.jar not found and system gradle is unavailable.
    echo Open this project in Android Studio once or run "gradle wrapper".
    exit /b 1
)

java -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
