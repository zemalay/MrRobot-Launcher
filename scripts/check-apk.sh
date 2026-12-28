#!/usr/bin/env bash
# Fails if the APK breaks the "light" promises: size and permissions.
set -euo pipefail

apk="${1:?usage: check-apk.sh <apk>}"
max=5767168 # 5.5 MB, since all 38 fonts are in the app
sdk="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
aapt2="$(ls -d "$sdk"/build-tools/*/aapt2 | sort -V | tail -1)"

size=$(wc -c < "$apk" | tr -d ' ')
echo "size: $size bytes (limit $max)"
permissions="$("$aapt2" dump permissions "$apk")"
echo "$permissions"

status=0
if [ "$size" -gt "$max" ]; then
    echo "FAIL: APK is over the size limit"
    status=1
fi
# Every permission is a decision of its own, so only these may be asked for
allowed="android\.permission\.(REQUEST_DELETE_PACKAGES|SET_WALLPAPER)|io\.github\.zemalay\.mrrobot(\.[a-z]+)?\.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
extra="$(grep '^uses-permission' <<< "$permissions" | grep -vE "name='($allowed)'" || true)"
if [ -n "$extra" ]; then
    echo "FAIL: permission that is not on the list"
    echo "$extra"
    status=1
fi
exit $status
