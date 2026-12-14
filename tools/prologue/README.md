# 开场复演

这个工具用编译出的 Kotlin 类对两条固定拖动路线做回放，按 90 Hz 更新游戏状态，每三个时刻给本地 WebGL 渲染器输出一次游戏姿态。它复用青龙、金蝶、茶盏、河街和声效资产。桌面上的灯光、文字、远景和水面由 Three.js 近似重建，不能用于评估头显画质或帧率。

从项目根目录执行。需要 JDK 17、可在类路径中找到的 Kotlin 标准库、Node.js、palm 目录声明的 Node 依赖、Chrome 及 ffmpeg。先运行 Android 单元测试，再把 Kotlin 标准库的 jar 路径设为 KOTLIN_JAR。

```sh
mkdir -p evidence/spark
export CLASSPATH="app/build/tmp/kotlin-classes/debug:$KOTLIN_JAR:evidence/spark"
javac -d evidence/spark tools/prologue/Take.java
java Take dodge > evidence/spark/dodge.json
java Take steal > evidence/spark/steal.json
export NODE_PATH="$PWD/palm/node_modules"
export FF=ffmpeg
node tools/prologue/record.cjs check
node tools/prologue/record.cjs dodge steal
```

两个 MP4 是无声画面。各自 JSON 中的 events 是实际的游戏触发时间，可与 tools/mix-recording.py 配套使用。
