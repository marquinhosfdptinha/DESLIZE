#!/bin/bash
# Instala JDK 17, Android SDK e Gradle (só na 1a vez) e gera o APK
set -e
cd "$(dirname "$0")"
sudo apt-get update || true
sudo apt-get install -y openjdk-17-jdk-headless unzip wget
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export ANDROID_HOME=$HOME/android-sdk
unset ANDROID_SDK_ROOT
SM=$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager
if [ ! -x "$SM" ]; then
  wget -O /tmp/cli.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
  mkdir -p $ANDROID_HOME/cmdline-tools
  unzip -qo /tmp/cli.zip -d $ANDROID_HOME/cmdline-tools
  mv $ANDROID_HOME/cmdline-tools/cmdline-tools $ANDROID_HOME/cmdline-tools/latest
fi
yes | $SM --licenses > /dev/null
$SM "platforms;android-35" "build-tools;34.0.0" "platform-tools"
if [ ! -d $HOME/gradle-8.9 ]; then
  wget -O /tmp/gradle.zip https://services.gradle.org/distributions/gradle-8.9-bin.zip
  unzip -qo /tmp/gradle.zip -d $HOME
fi
$HOME/gradle-8.9/bin/gradle assembleDebug --no-daemon
echo "APK: $(pwd)/app/build/outputs/apk/debug/app-debug.apk"
