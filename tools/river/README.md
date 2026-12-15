# 月河近景回放

这是独立的桌面检查工具。它从 Android 编译产物加载 Kotlin 逻辑，以 90 Hz 驱动一次预设操作，按 30 fps 输出 12 秒近景。目标是核对鱼身、鱼鳍、触水点和水纹的关系。它共用游戏网格、骨骼动画和贴图，另设 Three.js 灯光、相机和水面材质。请用模拟器或头显检查最终构图和性能。

在仓库根目录运行。先执行 Gradle 的 assembleDebug，准备 JDK 17、与项目匹配的 Kotlin 标准库、Node.js、Chrome、FFmpeg 和 Python 3。KOTLIN_JAR 指向 kotlin-stdlib 的 jar，NODE_PATH 指向装好 three、esbuild 和 playwright 的 node_modules 目录。

```sh
export PICO_VERIFY_EVIDENCE="$PWD/evidence/river24"
mkdir -p "$PICO_VERIFY_EVIDENCE"
export CLASSPATH="app/build/tmp/kotlin-classes/debug:$KOTLIN_JAR:$PICO_VERIFY_EVIDENCE"
javac -d "$PICO_VERIFY_EVIDENCE" tools/river/RiverTake.java
java RiverTake > "$PICO_VERIFY_EVIDENCE/take.json"
export FF="${FF:-ffmpeg}"
node tools/river/record.cjs check
node tools/river/record.cjs
node -e "require('fs').writeFileSync('evidence/river24/events.json',JSON.stringify(require('./evidence/river24/take.json').events))"
python3 tools/mix-recording.py
"$FF" -i "$PICO_VERIFY_EVIDENCE/closeup.mp4" -i "$PICO_VERIFY_EVIDENCE/app-cues.wav" -map 0:v -map 1:a -c:v copy -c:a aac -t 12 -movflags +faststart -y "$PICO_VERIFY_EVIDENCE/river-replay.mp4"
```

check 只渲染九个采样帧。录制过程使用无窗口 Chrome 和 Metal，适用于 macOS。声音由游戏事件触发的本地采样合成。

## 模拟器重玩检查

第一局通关后，让游戏保持在前台。在仓库根目录运行下面的命令，将 PORT 换成 adb devices 列出的模拟器端口。

```sh
adb -s emulator-PORT shell sh < tools/river/replay-check.sh
```

脚本通过空格触发重玩，重新点亮三莲，先试一次过早提珠，再等鱼咬住月珠后提起。检查第二次进入 LURE 时材质仍有效，并要求同一进程再次达到 DONE。此检查覆盖空间渲染和键盘路径，手势需要另用头显验证。
