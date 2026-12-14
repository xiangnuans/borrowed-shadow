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
