#!/bin/sh

APP_HOME=$(cd -P "$(dirname "$0")" && pwd)
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$CLASSPATH" ]; then
    echo "gradle-wrapper.jar not found. Trying system 'gradle'..."
    if command -v gradle >/dev/null 2>&1; then
        exec gradle "$@"
    fi
    echo "Error: Neither gradle-wrapper.jar nor system 'gradle' was found."
    echo "Open this project in Android Studio once, or run 'gradle wrapper' to generate gradle-wrapper.jar."
    exit 1
fi

exec java -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
