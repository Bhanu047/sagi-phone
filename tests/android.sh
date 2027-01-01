#!/bin/bash
# Builds the Android app, tries it in a pretend phone with the real Qwen, and makes the install file. Runs on Linux (GitHub).
set -euo pipefail; cd "$(dirname "$0")/../android"; ENGINE=b12939; PC_SAGI=973ccf6cb1662a26bba80d7ce3b7504664f1316a
trap 'echo "::error::failed at line $LINENO: $BASH_COMMAND"' ERR
[ -x gradlew ] || (mkdir -p /tmp/w && cd /tmp/w && touch settings.gradle && gradle -q wrapper --gradle-version 8.14.3 && cp -R gradlew gradle "$OLDPWD/")
g() { ./gradlew -q --console=plain "$@" > /tmp/g.log 2>&1 || { grep -vE "^warning|^\s*$" /tmp/g.log | grep -nE "error|Error|FAILED|What went|> " | sed -n 1,50p; { L=$(grep -vE "^warning|^\s*$" /tmp/g.log | grep -E "error|Error|FAILED|What went|> " | sed -n 1,8p); [ -n "$L" ] || L=$(tail -20 /tmp/g.log); printf '%s\n' "$L" | sed 's/^/::error::/'; }; tail -30 /tmp/g.log; exit 1; }; }
# The socket unit tests need no phone, no key and no llama.cpp.
T=$ANDROID_HOME/cmdline-tools/latest/bin; (yes || true) | $T/sdkmanager --licenses > /dev/null 2>&1 || true
if [ "${1:-}" = unit ]; then g testDebugUnitTest; echo "socket unit tests passed"; exit 0; fi
# The release build runs after these tests pass.
[ -d app/src/main/cpp/llama.cpp ] || git clone -q --depth 1 --branch $ENGINE https://github.com/ggml-org/llama.cpp app/src/main/cpp/llama.cpp
timeout 600 $T/sdkmanager 'cmake;3.31.6' > /dev/null 2>&1 < /dev/null; ls $ANDROID_HOME/cmake
if [ "${1:-}" = test ]; then
  SAGI_ABI=x86_64 g assembleDebug; ls -la app/build/outputs/apk/debug/*.apk; unzip -l app/build/outputs/apk/debug/app-debug.apk | grep "lib/" | awk '{print $1,$4}'
  export ANDROID_AVD_HOME=/tmp/avd; mkdir -p $ANDROID_AVD_HOME; I="system-images;android-${ANDROID_TRY:-34};google_apis;x86_64"; (yes || true) | timeout 900 $T/sdkmanager "$I" emulator platform-tools > /dev/null 2>&1; echo "tools ready $(date +%T)"; echo no | $T/avdmanager -s create avd -f -n sagi -k "$I" -d pixel_7 > /dev/null; ls $ANDROID_AVD_HOME; df -h /tmp | tail -1; free -g | sed -n 2p
  sudo chmod 666 /dev/kvm; ($ANDROID_HOME/emulator/emulator -avd sagi -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 6144 -cores 4 -partition-size 8000 > /tmp/emu.log 2>&1 &)
  export PATH=$ANDROID_HOME/platform-tools:$PATH; timeout 300 adb wait-for-device || { tail -40 /tmp/emu.log; exit 1; }; for i in $(seq 100); do [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ] && break; sleep 3; done; echo "phone started $(date +%T)"; sleep 8
  adb shell pm disable-user --user 0 com.android.vending > /dev/null 2>&1 || true; timeout 300 adb install -g app/build/outputs/apk/debug/app-debug.apk; adb logcat -c; for a in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $a 0; done; which convert > /dev/null || sudo apt-get install -y -q imagemagick > /dev/null 2>&1
  # Sagi on a computer, with one chat and one task to share. The pretend phone reaches it at 127.0.0.1.
  P=/tmp/pc; rm -rf $P /tmp/pcsagi; mkdir -p $P/home /tmp/pcsagi; (cd /tmp/pcsagi && git init -q && git fetch -q --depth 1 https://github.com/Bhanu047/sagi-ai $PC_SAGI && git checkout -q FETCH_HEAD); cp -R /tmp/pcsagi/www $P/www; (cd /tmp/pcsagi/helper && go build -o $P/sagi-helper .); K=android_test_key_1234567
  echo 'localStorage.setItem("sagi.settings",JSON.stringify({name:"Bhanu",phone:"'$K'",phoneOn:true,tasks:[{id:"pctask1",text:"Task from the PC",due:0,done:false}]}));localStorage.setItem("sagi.chat.pcchat1",JSON.stringify({id:"pcchat1",title:"Chat from the PC",t:Date.now(),m:[{r:"user",c:"hello PC"},{r:"assistant",c:"Hi Bhanu"}]}));setTimeout(()=>location="/",500)' > $P/www/seed.js; echo '<script src="/seed.js"></script>' > $P/www/seed.html
  (cd $P && HOME=$P/home SAGI_NO_OPEN=1 ./sagi-helper -no-window > helper.log 2>&1 &) ; sleep 2; (google-chrome --headless=new --no-first-run --no-sandbox --user-data-dir=$P/chrome --remote-debugging-port=9333 http://localhost:8765/seed.html > $P/chrome.log 2>&1 &); sleep 8; adb reverse tcp:8766 tcp:8766
  adb shell am start -W -n com.bhanuvejendla.sagi/.Main | grep -E "Status|TotalTime"; sleep 6; for i in 1 2 3; do adb shell pidof com.bhanuvejendla.sagi > /dev/null && break; echo "started again"; adb logcat -d -t 400 | grep -iE "died|killing|fatal|sagi.*(exit|crash)" | tail -8; sleep 15; adb shell am start -W -n com.bhanuvejendla.sagi/.Main > /dev/null; sleep 8; done
  echo "tests start $(date +%T)"; timeout 2700 node ../tests/android.mjs $K > /tmp/tests.log 2>&1 || { grep -E "FAILED|FAIL|Error|error|not |Wrong" /tmp/tests.log | tail -8 | sed 's/^/::error::/'; tail -30 /tmp/tests.log; timeout 60 adb logcat -d | grep -E "AndroidRuntime|sagi|DEBUG|chromium" | tail -60; exit 1; }
else
  SAGI_ABI=arm64-v8a g assembleRelease; rm -rf /tmp/apk; mkdir -p /tmp/apk; cp app/build/outputs/apk/release/app-release.apk /tmp/apk/Sagi-Android.apk; ls -la /tmp/apk; unzip -l /tmp/apk/Sagi-Android.apk | grep "lib/" | awk '{print $1,$4}'; [ $(unzip -l /tmp/apk/Sagi-Android.apk | grep -c libggml-cpu) -gt 3 ]; $(ls -d $ANDROID_HOME/build-tools/* | tail -1)/apksigner verify --print-certs /tmp/apk/Sagi-Android.apk
fi
