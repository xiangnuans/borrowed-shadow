# 借影成戏 · 盏中江南

小龙追着你手里的夜明珠。它一抬头，绢幕上那道影子先张了嘴。

这个分支的默认入口是 Android Spatial 2.7（18），使用 Kotlin、Compose 和 PICO Spatial SDK 6.3.4。包名为 `com.xiangnuan.shadowtheatre`，面向 API 35、arm64-v8a。离线运行。开场的「一嚏成蝶」和回礼的「借月引鲤」仅在原生版提供。Mac 上的独立 WebGL 版本见 [palm](palm/README.md)。

## 开场定位

戴好头显，坐稳或站稳，平视希望摆放戏台的方向。2.7 在开场读取头显位置和水平朝向，珠子在前方约 94 厘米、视线下方约 6.5 厘米，桌面比双眼低约 27 厘米。定位后戏台保持原位。换坐姿后可在逗龙时点击右上角「点此归位」，模拟器可按 R。重新定位保留进度。

首次启动、返回前台或手动归位时，先等待稳定的头显姿态。请保持平视片刻。追踪暂不可用时会自动重试，不按固定离地高度放置桌面。若长时间不出现戏台，请检查系统的空间追踪状态与环境照明。坐姿及朝向通过 PICO 模拟器的相机位姿测试，仍需实体头显核对手势和舒适度。

新版保留青瓷盏、七鲤抱月和按点灯顺序回奏的体验。它是 Vibe Lab 日常更新分支。原参赛版为 2.4（b27adf8）。

## 怎样玩

| 场景 | 空间操作 | 模拟器复现示例 |
| --- | --- | --- |
| 逗龙 | 捏住珠子，移到鼻尖等一会儿。见到「快躲」时迅速把珠子移开约 8 厘米，或让影子把它叼住。 | 左 4 次，等影子叼住 |
| 一嚏成蝶 | 躲开后，青龙一声喷嚏，金蝶从鼻尖飞出。等一只停在珠子上，把珠子带进茶盏就能直接夜航。也能回到鼻尖再逗它。 | 在扑击时向右 5 次、向上 2 次。等蝶停稳，向右 2 次、向下 5 次。 |
| 夺珠 | 松手，重新捏珠往右下方拽。中途松手可以重新抓。 | 右 3 次、下 2 次 |
| 入盏 | 重新捏珠，放入右侧茶盏。 | 右 7 次、下 3 次 |
| 夜航 | 拖珠引船，前后推拉或上下移动都能控制远近。松手，船会慢慢停。让船靠近三朵莲花，顺序随意。 | 左 6 次、W 4 次。等花开，右 6 次、S 7 次。再等花开，右 6 次、W 7 次 |
| 捞月 | 重新捏住水面的光球，举向天上月亮。偏了松手再来。 | 向上 10 次 |
| 回礼 | 青龙出桥、回眸，吐出一颗月珠。等它停住再捏。 | 等出现「把月珠轻轻放到水面」 |
| 借月引鲤 | 将月珠压入涟漪，趁鱼没咬住就抬手会惊走它，随时可以再试。听见铃声、珠子变亮后提起。 | 下 4 次，可按空格松手。等 1.1 秒，上 7 次 |
| 鱼灯巡游 | 捏月珠在空中画弧。七尾锦鲤分先后沿着光迹游过，停笔后散成环。点右上角「点此重游」重开。 | 方向键、W 和 S 移动。空格重开 |

键盘每步移动 4 厘米，空格也可模拟松开。Tab 可以切换到偏转 22 度的视角检查模型。键盘只用于复现流程，仍需在头显验证手势方向、抓取距离、遮挡与舒适度。

## 一嚏成蝶

1.9 的青龙分三层梳理两侧鬃毛，每层三段骨骼，发梢在转头后延迟摆动。眼眶、颧弓和下颌有独立的起伏，玉鳞的缺口、划痕和剥落处会影响颜色、法线及反光。材质贴图和动作都嵌入 GLB。开场时暖光随月珠移动。

青龙的侧头、耳尖、眉弓、眼睛、下颌、须和前爪由 Blender 骨骼驱动。玩家移动月珠时，游戏根据珠子的位置调整整体朝向。龙影仍是独立的幕上剪影。金蝶能落在珠子上，另有三只在杯口引路。金蝶由左右独立振动的翅膀和躯干组成，位置随月珠运动。

- `ButterflyBeat.kt` 按游戏状态选择动作段。动画前六秒保留出桥动作，导出的 GLB 保留 Blender 帧号，开场从第 151 帧（151/24 秒）开始。咬合时机和入盏条件由本地逻辑处理，镜头不移动。
- `app/src/main/assets/yuxie.glb` 是原生版的单网格骨骼资产。材质和近景造型见 `dragon/patina.py`。用 Blender 4.5 后台运行 `blender -b --factory-startup -t 2 --python-exit-code 1 -P dragon/atelier.py -- prologue` 重新制作。将生成的 `evidence/spark/Yuxie-lite.glb` 复制为上述文件。可在同一输出目录中打开可编辑的 `Yuxie.blend`，从第 151 帧检查开场。
- 运行 `node tools/prologue/check-finishes.cjs`，检查 GLB 内的玉鳞、铜角、鬃毛、虹膜、瞳孔、牙骨和高光七种材质及内嵌贴图。预览工具的 `node tools/prologue/record.cjs portrait` 使用 1280 × 720 的额外机位录制前 5.8 秒，`node tools/prologue/record.cjs dodge` 录制 12 秒固定游戏机位。两者都使用 `Take.java` 的同一条躲闪轨迹。
- 在预览工具的 Node 环境运行 `node tools/prologue/check-pose.cjs`，检查鬃毛蒙皮、摆动、待机循环和扑珠分支的衔接，再检查导出模型第 151 至 379 帧。固定开场姿态，从正面及左右各 15°、22° 检查两只后爪的投影是否仍在肩部后方。此检查不覆盖头显上的实际遮挡。
- `OpeningStance.kt` 让青龙追珠时绕前爪转身。用 `Take.java` 生成两条预览数据后，运行 `node tools/prologue/check-contact.cjs`，逐帧测量前爪尖在压低肩背时的滑动幅度、离开桌面的高度及最低点。
- 在根目录运行 `python3 tools/butterfly.py` 和 `python3 tools/chime.py` 可重建金蝶、色带和落珠音效。

## 茶盏开河

珠子入盏后，茶面映月，波纹由杯沿漫过桌面，绢幕向两侧拉开。先出现杯中的小船，再交给玩家。这个过程共 3.85 秒，镜头固定。`TeaTide.kt` 同时控制水位、幕布、船身和抓取点，`python3 tools/tide.py` 可重新生成水纹。交接时小船与月珠沿用夜航的起始位置。两项测试覆盖过渡顺序、逐帧位置和终点。

## 青龙回礼

捞月后出桥的青龙使用 [雨歇](dragon/README.md) 的轻量蒙皮模型。构建时直接使用原生版资产，无需运行 Blender。由 `FlightPose.kt` 控制舞台位置和动画进度。前 2.98 秒靠近，由骨骼完成回眸与点头。回礼到第 4.68 秒时，青龙逐渐退到左上方，把桥下空间留给月珠。等待重玩时只往复最后约 0.59 秒，避免从头飞一遍。

模拟器核对时可用 `adb logcat -s Yuxie:I Canal:I` 检查模型载入、动作时钟与场景切换。模型加载失败或缺少动画时会保留旧龙作为备用，检查时应同时核对画面。

## 借月引鲤

- 用月珠做同一个抓取目标。它可以留在水面，松手再捏不会丢失已得到的咬钩反馈。提早抬手只需再次点水。
- 青龙的出场动画与待机动作共享时钟。互动中龙身根据珠子位置俯身、偏转。鱼群的位置通过 `CarpFlight.kt` 按时间和珠子位置计算，每尾锦鲤沿曲线切向游动。胸鳍收放，尾柄与尾鳍依次摆动。停笔后，五条掠水，两条领鱼间歇跃起。鱼腹切入水面的瞬间，水花会留在接触点，波纹逐渐向外散开。
- 预生成的鱼身、尾鳍、荷叶、花瓣、花蕊、水光、天灯和色带已放入 app 资源。运行 `python3 tools/koi.py` 重建网格，运行 `python3 tools/pond_materials.py` 重建锦鲤斑纹、鳞片法线、薄鳍、夜空和河雾贴图。运行 `python3 tools/water.py` 重建水花贴图与入水声。这些脚本仅用 Python 标准库。

## 河面与莲灯

- 从茶桌切到月河后，青龙和鱼群共用冷色轮廓光与暖色补光。青龙穿过拱桥时，桥下两侧河雾分开，三道波纹依次向近处展开。
- 锦鲤转向有角速度上限，身体向弯内倾，尾柄和尾鳍依次跟随。离水后摆幅减小，落水后恢复。两条领鱼在水面短跃，执珠画线可以再次引鱼离水。回落时，鱼群根据花瓣漂移后的位置和停船点抬高游动弧线。
- [离线近景回放](tools/river/README.md)共用游戏的转向及摆尾逻辑，使用单独的桌面镜头和灯光。
- 三朵莲灯各有三层共 21 枚花瓣。船靠近时花苞微张，点亮后从外到内依次绽开。荷叶、花影和灯光随水面轻晃。
- 船尾的两道碎浪随速度衰减，停船后消失。远岸用弧面布景接上云层，桥前有分层河雾和摇曳的垂柳。两岸灯影沿不同相位的水波错动。
- `PondOptics.kt` 以正面视点估计水面的反射位置。船与月珠的倒影使用分段光纹近似。锦鲤的倒影从鱼身同一张贴图采样，切成水平方向的碎片，根据离水高度、朝向和深度调整明暗与宽度。大角度侧看时，光纹与物体可能错位。
- 提珠成功后，月珠自动回落。锦鲤从右侧跃起，游到龙头下方时压低弧线。重新捏珠仍可引导鱼群。
- 每次点亮莲花，桥下陆续漂出四盏纸灯。河灯沿两岸行进，提珠的正中位置保持通畅。
- `WaterContact.kt` 记录鱼腹入水的时间、位置和速度。水花先卷起再落下，两道余波留在原地持续 1.18 秒。提珠时能听见鱼群跃出水面的声音。
- 回归时观察船停后的尾浪、三盏花灯的先后顺序，以及鱼从画迹散开后擦水的位置。模拟器键盘可复现流程，空间手感和帧率须用头显验证。

## 构建和测试

准备 JDK 17、Android SDK 35 和 ANDROID_HOME。安装前注意与旧版共用包名，签名一致时会覆盖旧版。

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

- 安装包路径为 `app/build/outputs/apk/debug/app-debug.apk`。这是调试签名的试玩包。
- `CanalRun.kt` 按 90 Hz 固定步长处理夺珠、船体惯性、开花与捞月。七项开场测试覆盖时机、连续躲闪、落珠、入盏、追珠时支撑点、蹬起回落及夺珠瞬间的接触状态。场景测试覆盖六种点灯顺序、扑空、松手、茶盏深度、惊鱼、重新捏珠、鱼群活动范围和重玩。旧版测试保留。
- `CanalStage.kt` 连接空间拖动与模拟键盘。`CanalWorld.kt` 载入分件网格，驱动眼、颌、爪、船与花瓣。龙影是压扁的第二套龙网格。远景是弧面布景，水面和桌面沿水平网格延伸，适合正面与小角度侧看。背景素材与生成记录见 [art](palm/art/credits.txt)。
- 预生成资源已随源码保存。修改造型时可在 palm 目录使用 Node 22、npm install 和 node export-spatial.cjs 重新生成网格、色带和光晕纹理。浏览器的手掌图和屏幕空间倒影没有移入头显版。

---

<details>
<summary>历史版本 1.1 的设计、验证脚本与素材记录（以下操作和旧版脚本仅适用于 1.1）</summary>

# 借影成戏 · 咬尾、偷影、渡河

你拉出一条青龙，幕上的影子却咬住了它的尾巴。试试往不同方向挣脱。影子偷走的除了龙珠，还有你刚刚做过的动作。

这是 Android Spatial 1.1 (2) 的独立试玩分支，基于 Kotlin、Compose 和 PICO Spatial SDK 6.3.4。使用 API 35、arm64-v8a，包名为 `com.xiangnuan.shadowtheatre`。离线运行。主分支 1.0 和 [macOS Unity 预览](https://github.com/xiangnuans/borrowed-shadow/tree/unity) 保留旧玩法。

## 操作

| 幕 | 空间操作 | 模拟器键盘 |
| --- | --- | --- |
| 咬尾 | 拉出光扣，松开后再次捏住。横向或纵向拉开，再推向幕，保持片刻。 | 空格开场，向右 4 步、向上 3 步，再按 W 3 次。 |
| 偷影 | 点「追上去」观察金线，点「设伏」开始。用赤龙堵住两处藏珠点。高处向幕推，低处往回拉，圈变青后让龙嘴停在圈内。 | 空格确认。方向键移动，W 放大，S 缩小。错过后空格倒回当前段。 |
| 渡河 | 捏灯依次点亮两岸，回到河心，再抬高、前推，稳住灯让小龙过桥。 | 左右移动，回中线后上移 4 步，W 推 4 步，稳住 2.4 秒。空格重开。 |

转台或 Tab 查看幕后光路，再次切回幕前操作。时限仍然计时。短暂失手会让幼龙滑回，重新稳灯即可。第三幕最后出现两条影子。

## 玩法实现

- `ShadowSession.kt` 在挣脱时按空间位移采样，轨迹只留在内存。用横、纵偏移的最大幅度和方向选择第一处藏珠点，并把轨迹贴合到两段路线。第二段反向重演。动作快慢经过统一处理，单段飞行 2 秒，整段可用时间 6.5 秒。
- `StageOptics.kt` 计算灯、偶、幕的透视投影。大小和位置都符合条件才累计 18 步稳住时间，逻辑每秒 60 步。错过只重放当前段。
- `LanternRun.kt` 分别处理左右、提灯和推灯。`OpticalRig.kt` 将灯的高度和深度映射到拱桥的高度和跨度，按桥面位置与切线移动幼龙。
- `DragonSculpture.kt` 直接构造立体龙偶，头、眼睑、下颌可动。鳞甲、角箍、颊须、爪尖和尾鳍有独立几何。按法线采样玉色、鬃毛与角质色阶，`python3 tools/lacquer.py` 可重建三张色阶纹理。绢幕上的黑影为独立绘制的皮影角色。

## 本地验证

准备 JDK 17 和 Android SDK 35，设置 ANDROID_HOME。仓库不包含签名密钥或本机路径配置。

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
PICO_EMULATOR_DIR=/path/to/emulator PICO_VERIFY_SERIAL=emulator-XXXX PICO_VERIFY_EVIDENCE=evidence/film python3 tools/verify-emulator.py --video-only
PICO_VERIFY_EVIDENCE=evidence/film python3 tools/mix-recording.py
```

验证脚本使用专用测试模拟器。它会安装 Debug APK，重启此应用，用键盘触发一次落空与重试，再完成过桥。指定一个可用的模拟器序列号。录屏无现场声音，混音脚本按日志用应用音效生成音轨。空间手势与帧率需另行用实体设备验证。Release 构建产生未签名安装包。

## 早期角色概念
1.0 的青龙近景曾使用 ImageGen 原画制作的单视角深度网格。1.1 在开场和渡河统一使用可动的实体模型。以下为原版造型参考提示词。

> Original character design sheet for one striking traditional Chinese long dragon as a real hand-cut and dyed leather shadow puppet, shown extremely clearly in a single right-facing side profile on a flat warm ivory silk background. Single hero fills the wide landscape frame composition, entire head, body and tail readable. Adult regal dragon, slender S-curve body, lean lizard/horse-like head and long level snout, subtly narrowed almond eye of amber under a pronounced brow, tapered swept branching bronze antlers, long fine orbital whiskers, three or four sharp layered streamers of mane, restrained small claws, patterned scales, dark jade and oxidation green with russet leather edges and warm old gold incised lines, late imperial Chinese artisan material quality. Antique yet vivid, competent brush/detail painting, intricate incised texture inside a strong legible silhouette, maintain balanced breathing space and beautiful shapes. An object physically 3 mm thick, with subtle side highlights and tiny rivets at appropriate places. No goofy eyes, no cute baby proportions, no generic cartoon mouth, no anime, no neon, no wings, no coin or pearl, no separate other objects, no frame, no text, no captions. Concept reference for 3D rebuild, never a screenshot or UI.

## 绢幕素材

`app/src/main/assets/stage-silk.jpg` 与 `app/src/main/assets/stage-river.jpg` 由内置 ImageGen 创建并压缩为 JPEG。

> Create ONE original production texture for the illuminated stretched silk scenery of a Chinese shadow-puppet XR game called 借影成戏. This is a 2:1 ultra-wide background plate, straight on, edge-to-edge, texture with no mockup, no frame, absolutely no characters, no dragons, no letters, no signatures, no UI. Top 65 percent is a quiet, low-contrast light warm cream-amber silk field with distinctive very fine natural warp and weft, handling marks near corners and a very subtle round moon at x=72%, y=23%. Keep central 60 percent and left-middle serene and luminous so dark moving gameplay silhouettes will read. The bottom third holds beautifully detailed Chinese blue-green shanshui scenery, a receding river, yellow sandstone shore, dark moss-teal carved rocky ridges concentrated in lower right, tiny reeds on far edges. Build 3–4 receding depth planes with a wash of mist and glimmer of lamp light from behind. Qing-inspired artisan stage scenery, restrained mineral pigments, authentic ink-bloom, hand-brushed edges, faint golden fibers, flowing asymmetry, cinematic but legible, timeless artisan quality, high-resolution authentic macro silk feel. As an in-game asset rather than a full concept scene, the whole image is exactly the flat, edge-to-edge painted silk plane; do not add theatrical objects, drapes, actors, overhead scenery, or shadows cast by furniture.

> Create a single original 3D video game BASE COLOR texture for the surface of a Chinese painted-silk miniature river at twilight. Output square 1:1 edge-to-edge texture, orthographic overhead view looking DIRECTLY down onto water. Entire frame is moving water; no horizon, no riverbanks, no stones, no trees, no objects, no boats, no text, no margins, no borders. Colors deep midnight indigo-green, attractive mineral jade, wisps of muted pale jade foam, hints of amber reflected lanterns in broken glints. Thin wind ruffles appear as lots of short crosswise hand painted irregular elongated crescent strokes scattered across several scales, NOT parallel long lines. Organic soft pigment mixing and rippling darker transparent pools, mineral-paint scattering, subtle strokes of reflected warmth where the water flattens. High-end perception like a textured shanshui painting on warm silk mixed with understated cinematographic lighting, deep contrast with readability, no overexposure, no perfectly repeating pattern, no obvious tiling, no straight road-like or lengthwise streaks, no tropical beach colors. Readable from an oblique angle when mapped onto real 3D geometry. Do not use existing art or intellectual property.

`app/src/main/assets/river-stone.jpg` 与 `app/src/main/assets/puppet-hide.jpg` 分别是河岸和龙偶的内置 ImageGen 底色贴图。

> Generate a square PBR diffuse base-color texture image for a 3D miniature mountain river diorama. Flat evenly lit edge-to-edge macro scan of weathered wet slate and grey-green sandstone from a riverbank, with fine broken diagonal strata, tight hairline cracks, small fragmented charcoal plates, some muted moss and pale quartz flecks. Gray, charcoal, subdued green and a little ochre. Have lots of closely spaced photoreal naturally varying detail visible when viewed at a few feet. Materials physically plausible, from an actual handbuilt artisan model landscape or real stone. No compositional focal point, no background, no sky, no loose distinct centered objects, no frame, no words, no shadows cast on it, no strong directional lighting. This fills the whole image as a texture to map across an existing low-poly mesh. Original.

> One square photoreal production BASE COLOR macro texture for traditional thin translucent cowhide cut-sheet shadow theatre puppetry. Fill the entire image with plain uncolored, pale warm straw and ivory textured parchment, real mottled translucent leather with fine fiber grain, scattered faint pores, very subtle worn dark speckles and nuanced light irregularities. High-key mid-light neutral base-color texture designed to be multiplied by dark green pigment in a 3D material, even diffuse frontal illumination, tactile yet no strong directionality. No recognizable scene, no cut silhouettes, no objects, no writing, no stamp, no illustration, no border. Original.

</details>
