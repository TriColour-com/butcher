#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

GRADLE_VERSION=8.8
LOCAL_GRADLE="$PWD/.gradle-local/gradle-$GRADLE_VERSION"

if ! command -v java >/dev/null 2>&1; then
  echo 'ERROR: Install JDK 17 first.' >&2
  exit 1
fi
if ! java -version 2>&1 | grep -Eq 'version "17([.]|\")'; then
  echo 'ERROR: This Forge 1.20.1 project targets Java 17. Select a JDK 17.' >&2
  exit 1
fi

if command -v gradle >/dev/null 2>&1; then
  GRADLE=(gradle)
else
  if [[ ! -x "$LOCAL_GRADLE/bin/gradle" ]]; then
    mkdir -p .gradle-local
    ARCHIVE="${TMPDIR:-/tmp}/gradle-$GRADLE_VERSION-bin.zip"
    echo "Downloading Gradle $GRADLE_VERSION..."
    if command -v curl >/dev/null 2>&1; then
      curl -fL "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$ARCHIVE"
    else
      wget "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -O "$ARCHIVE"
    fi
    unzip -q -o "$ARCHIVE" -d .gradle-local
  fi
  GRADLE=("$LOCAL_GRADLE/bin/gradle")
fi

"${GRADLE[@]}" --no-daemon clean build
printf '\nBuild completed. JAR files:\n'
find build/libs -maxdepth 1 -type f -name '*.jar' -print
