#!/usr/bin/env bash
# Build the unsigned OpenHarmony sample without changing the DevEco project.
set -euo pipefail
cd "$(dirname "$0")/.."
root=$PWD
tools="${GEARUI_OHOS_TOOLS:-$HOME/Library/Caches/GearUI/openharmony-26}"
export PATH="$tools/ohpm/bin:$PATH"
export OHOS_BASE_SDK_HOME="${OHOS_BASE_SDK_HOME:-$tools/sdk}"
sdk="$OHOS_BASE_SDK_HOME/26.0.0"
HVIGOR_JS="${HVIGOR_JS:-$tools/cli/node_modules/@ohos/hvigor/bin/hvigor.js}"
[[ -f "$HVIGOR_JS" ]] || { echo "Missing $HVIGOR_JS" >&2; exit 1; }
for component in native ets js previewer toolchains; do
    test -f "$sdk/$component/oh-uni-package.json" || { echo "Missing $sdk/$component" >&2; exit 1; }
done
"$sdk/native/build-tools/cmake/bin/ninja" --version
command -v ohpm
export NODE_PATH="$(cd "$(dirname "$HVIGOR_JS")/../../.." && pwd)"
unset DEVECO_SDK_HOME
# KBA takes the version directory. Hvigor takes its parent.
OHOS_SDK_HOME="$sdk" ./gradlew -c settings.ohos.gradle.kts :sample:linkSharedDebugSharedOhosArm64 "$@"
export OHOS_SDK_HOME="$OHOS_BASE_SDK_HOME"
out="$root/sample/build/outputs/openharmony"
mkdir -p "$out"
stage=$(mktemp -d "$root/sample/build/ohos.XXXXXXXX")
trap 'rm -rf "$stage"' EXIT
host="$stage/ohosApp"
mkdir -p "$host/entry" "$stage/src/commonMain"
cp -R sample/src/commonMain/assets "$stage/src/commonMain/"
cd sample/ohosApp
cp -R AppScope hvigor hvigorfile.ts build-profile.json5 oh-package.json5 .ohpmrc "$host/"
cp -R entry/{src,hvigorfile.ts,build-profile.json5,oh-package.json5,obfuscation-rules.txt} "$host/entry/"
cd "$host"
mkdir -p entry/libs/arm64-v8a entry/src/main/cpp/thirdparty/biz_entry
bin="$root/sample/build/bin/ohosArm64/sharedDebugShared"
cp "$bin/libshared.so" entry/libs/arm64-v8a/
cp "$bin/libshared_api.h" entry/src/main/cpp/thirdparty/biz_entry/

# OpenHarmony uses numeric API levels below 26 and calls the phone type default.
node <<'JS'
const fs = require('node:fs');
function edit(path, update) {
  const json = JSON.parse(fs.readFileSync(path, 'utf8'));
  update(json);
  fs.writeFileSync(path, JSON.stringify(json, null, 2));
}
edit('build-profile.json5', ({app}) => {
  const p = app.products.find(p => p.name === 'default');
  p.runtimeOS = 'OpenHarmony';
  p.compileSdkVersion = '26.0.0';
  for (const key of ['targetSdkVersion', 'compatibleSdkVersion']) {
    p[key] = Number(p[key].match(/\((\d+)\)$/)[1]);
  }
});
edit('entry/src/main/module.json5', ({module}) => {
  module.deviceTypes = module.deviceTypes.map(t => t === 'phone' ? 'default' : t);
});
for (const path of ['oh-package.json5', 'hvigor/hvigor-config.json5']) {
  const text = fs.readFileSync(path, 'utf8');
  fs.writeFileSync(path, text.replace(/"modelVersion"\s*:\s*"5\.0\.0"/, '"modelVersion": "6.0.0"'));
}
JS
ohpm install --all
node -e 'console.log("Resolved renderer:", JSON.parse(require("fs").readFileSync("entry/oh_modules/@kuikly-open/render/oh-package.json5", "utf8")).version)'
node "$HVIGOR_JS" --mode module -p product=default -p module=entry@default assembleHap --no-daemon
hap=entry/build/default/outputs/default/entry-default-unsigned.hap
python3 "$root/scripts/check_ohos_hap.py" "$hap" "$bin/libshared.so"
cp "$hap" "$out/"
echo "$out/${hap##*/}"
