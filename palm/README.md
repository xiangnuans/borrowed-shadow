# 借影成戏 · 盏中江南

在 Mac 的 Chrome 中打开交付的单文件 HTML 即可离线玩，需要 WebGL 2。首次按下鼠标后开启雨声和音效。全程用鼠标或触控板按住拖动，无须键盘。

### 玩法

1. 拿珠子蹭小龙的额头，再停到它的鼻尖附近。留意身后的影子，张嘴时抽走珠子能骗它扑空。
2. 被叼走以后，用手影抓住龙珠，向外拽。如果没拉够距离就松手，试试再抓一次。
3. 把珠子带到右边的茶盏。进入水乡后拖动珠子引船靠近三朵睡莲，先后顺序随意。船体有惯性，松手后会慢慢停下。
4. 灯全亮后，按住水中的月亮送回天上的光圈。错过时，月影会回到水面。看过放灯，单击重玩。

### 制作范围

- dragon.js 建立三维网格、移动颈部、腕部、爪趾和眼睛，使用自定义材质模拟漆面、磨损和珠光。play.js 另渲染龙影，附加手影。
- craft.js 建立瓷盏、乌篷船、花瓣和灯芯。river-state.js 控制引船、船尾波纹、睡莲让路和捞月。reflection.js 在屏幕空间渲染船与花的镜像，叠加水面扰动。canal.js 负责夜景合成和飞龙出桥。sound.js 合成雨声和事件音效。
- 摄像机视角固定。作坊、托掌和水乡远景使用静态素材，提示词见 art/credits.txt。水面叠加程序生成的高光、波纹和模型倒影。船的位置与水面交互按二维平面计算。未接入裸手追踪或实体头显。本样片独立于 Android Spatial 及 Unity 工程，未更改参赛入口。

### 本地重建和验证

使用 Node 24 与本机 Chrome。进入源码目录运行以下命令。

```sh
npm install
npm run build
mkdir -p ../evidence/canal
node routes.mjs
npm test
node live.cjs
```

- build.html 已内联 Three.js、许可和素材。
- routes.mjs 以六种顺序验证点灯通关、未入盏、静置不亮、奖励只触发一次和重开。
- verify.cjs 使用固定时间步与浏览器鼠标事件，检验扑空、被抢、松手重试、入盏、三朵莲灯、捞月失败与通关重玩。live.cjs 在正常运行的页面检查前半段实时操作。
- node verify.cjs --movie 使用脚本驱动同一套游戏逻辑，以每秒 24 帧导出 33 秒演示，音轨由游戏事件离线合成。回放不反映设备实时帧率。

有 ffmpeg 时可以用以下命令编码。

```sh
ffmpeg -framerate 24 -i ../evidence/canal/playback/%04d.jpg -f s16le -ar 24000 -ac 1 -i ../evidence/canal/playback/track.raw -c:v libx264 -pix_fmt yuv420p -crf 16 -c:a aac -movflags +faststart demo.mp4
```

## 雨歇 · 出桥动作

捞月后会出现用 Blender 分段绑定的青龙。等待它回礼，移动指针可以让它仰头、低头或回看，再点画面返回作坊。开场幼龙沿用上版。这里用的是 [雨歇的轻量模型](../dragon/README.md)，构建时直接内联二进制资源。新的录屏须重新制作，旧录屏保留原来的动作。
