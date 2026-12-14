# 借影成戏 · 掌中龙

Mac 浏览器交互样片，独立于 Android Spatial 和 Unity。双击交付的单文件 HTML 即可离线玩。需要 WebGL 2，建议使用 Chrome。首个按压动作开启声音。

按住鼠标或触控板拖动龙珠。先用珠子蹭小龙的额头，再停到鼻尖附近。观察幕上的眼睛和嘴，及时撤开可以骗它扑空。如果珠子被叼走，把手影移到珠子上，按住再向任意方向拉开约画面宽度的九分之一。半路松手会被抢回，可以立刻再抓。珠子回到手心后等提示出现，点一下重玩。

## 制作与范围

- dragon.js 生成三维网格、移动关节、鬃毛和尾部顶点动画，使用自定义材质模拟漆面、磨损与珠光。没有用概念图替代三维角色。
- play.js 将龙头模型单独投影到屏幕空间，附加影颈、眼和手影。房间与左手为固定视角的两张静态素材，生成记录在 art/credits.txt。右手由指针位置驱动。没有头显定位、裸手追踪、房间漫游或茶碗水乡关卡。
- game.js 负责停留引诱、扑击锁定、躲闪、抢夺及重试。sound.js 生成环境雨声与短音效。
- 本目录不是 PICO 安装包，未替代原工程入口。

## 复现

在本目录运行 npm install 和 npm run build。打开 build.html。构建时 Three.js 和素材均内联，保留 Three.js 许可。测试使用本机 Chrome 和 Playwright，先在上一级建立 evidence 目录。

- npm test 用浏览器鼠标事件驱动游戏，固定时间步，核对扑空、被抢、松手、重试、成功和再开一局。
- node live.cjs 在正常页面上运行两秒帧回调采样和一次引诱，单独检查实时输入。
- node verify.cjs --movie 以 24 fps 固定时间步重演操作，导出画面与同一音效事件的离线混音。视频不是设备录屏或性能基准。需要约 150 MB 临时空间。

如有 ffmpeg，可用以下命令编码演示。

```sh
ffmpeg -framerate 24 -i ../evidence/playback/%04d.jpg -f s16le -ar 24000 -ac 1 -i ../evidence/playback/track.raw -c:v libx264 -pix_fmt yuv420p -crf 16 -c:a aac -movflags +faststart demo.mp4
```
