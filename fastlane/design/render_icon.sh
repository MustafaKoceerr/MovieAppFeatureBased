#!/bin/bash
# Renders the PNGs of the icon from fastlane/design/icon/*.svg: the legacy launcher icons
# (Android 7) and the 512 px Play icon. Needs Google Chrome and macOS sips.
set -euo pipefail
cd "$(dirname "$0")/../.."
CHROME="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
TMP=$(mktemp -d)
render() { # svg name -> 512 px png with a transparent ground
  printf '<body style="margin:0;background:transparent"><img src="file://%s" width="512" height="512">' "$PWD/fastlane/design/icon/$1.svg" > "$TMP/$1.html"
  "$CHROME" --headless=new --disable-gpu --hide-scrollbars --default-background-color=00000000 \
    --window-size=512,512 --screenshot="$TMP/$1.png" "file://$TMP/$1.html" >/dev/null 2>&1
}
render moviecompass-rounded; render moviecompass-round; render moviecompass-square
for pair in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192; do
  dir=app/src/main/res/mipmap-${pair%%:*}; px=${pair##*:}
  rm -f "$dir"/ic_app_logo.webp "$dir"/ic_app_logo_round.webp
  sips -z "$px" "$px" "$TMP/moviecompass-rounded.png" --out "$dir/ic_app_logo.png" >/dev/null
  sips -z "$px" "$px" "$TMP/moviecompass-round.png" --out "$dir/ic_app_logo_round.png" >/dev/null
done
mkdir -p fastlane/metadata/android/en-US/images
cp "$TMP/moviecompass-square.png" fastlane/metadata/android/en-US/images/icon.png
rm -rf "$TMP"
