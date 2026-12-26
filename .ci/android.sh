#!/bin/bash -ex

export NDK_CCACHE=$(which ccache)

if [ ! -z "${ANDROID_KEYSTORE_B64}" ]; then
    export ANDROID_KEYSTORE_FILE="${GITHUB_WORKSPACE}/ks.jks"
    base64 --decode <<< "${ANDROID_KEYSTORE_B64}" > "${ANDROID_KEYSTORE_FILE}"
fi

cd src/android
chmod +x ./gradlew
# Grape3DS: só o APK vanilla release (arm64), com erro visível nas annotations
set +e
./gradlew assembleVanillaRelease --stacktrace 2>&1 | tee /tmp/gradle.log
GRADLE_EXIT=${PIPESTATUS[0]}
set -e
if [ "$GRADLE_EXIT" -ne 0 ]; then
    echo "::error::Grape3DS gradle falhou (exit $GRADLE_EXIT)"
    grep -E "^(e:|FAILURE|What went wrong|Execution failed|error:|.*error:)" -A3 /tmp/gradle.log | head -60 | while IFS= read -r line; do echo "::error::$line"; done
    tail -40 /tmp/gradle.log | while IFS= read -r line; do echo "::error::$line"; done
    exit "$GRADLE_EXIT"
fi
mkdir -p app/build/bundle
cp app/build/outputs/apk/vanilla/release/*.apk app/build/bundle/

ccache -s -v

if [ ! -z "${ANDROID_KEYSTORE_B64}" ]; then
    rm "${ANDROID_KEYSTORE_FILE}"
fi
