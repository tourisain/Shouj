#!/bin/sh

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd -P)
VERSION=9.9.3

# Prefer an already installed distribution (offline-friendly).
LOCAL_GRADLE=$(find "$HOME/.gradle/wrapper/dists" -path "*/gradle-$VERSION/bin/gradle" -type f 2>/dev/null | sort -V | tail -1)
if [ -n "$LOCAL_GRADLE" ] && [ -x "$LOCAL_GRADLE" ]; then
    exec "$LOCAL_GRADLE" "$@"
fi

CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar

if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVACMD=$JAVA_HOME/bin/java
else
    JAVACMD=java
fi

exec "$JAVACMD" \
    -Dorg.gradle.appname=gradlew \
    -classpath "$CLASSPATH" \
    org.gradle.wrapper.GradleWrapperMain "$@"
