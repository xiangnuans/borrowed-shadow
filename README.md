# 借影成戏 · 双龙戏珠

PICO Spatial 原型。玩家从绢幕里借出青龙，先排练一段走位，再和自己刚排好的影戏搭档。绢幕使用原创青绿山水画面。龙偶的皮片、镂花、操纵杆、灯和戏台各自是空间实体。系统根据灯和影偶的位置计算幕上的影子。

## 两个版本

- **参赛版本** · 仓库根目录是 Android Gradle 工程。使用 Kotlin、Compose 和 PICO Spatial SDK，模块为 `app`，包名 `com.xiangnuan.shadowtheatre`，v1.0 (1)，Android API 35，arm64-v8a。无需联网或登录。
- **独立预览** · 同一作品的 [Unity 分支](https://github.com/xiangnuans/borrowed-shadow/tree/unity) 用于 macOS 预览。参赛时只选 main 的完整提交号，项目路径为仓库根目录。

## 怎么玩

1. 捏住绢幕前的金色光扣，向自己拉，再松手。青龙会离开绢幕，停在手边。键盘可按空格体验开场。
2. 左右拖动光扣再停手。青龙会用眼神追随，停手后先吸气，再打喷嚏散出金粉。完成这段互动后可以录青龙，5.2 秒后自动收录。键盘用左右方向键。
3. 重演青龙，操纵赤龙跟进。方向键可移动，W 靠灯，S 靠幕。赤龙提前靠近时，青龙会护住宝珠。先让龙嘴对齐，再稳住半拍。咬合时可以看到下颌动作、两条龙各自回弹和宝珠移动。落珠后可倒回交接前两秒，沿用青龙原来的走位重试。
4. 宝珠掉进从绢幕延伸出来的河里，成为一盏顺流走的莲灯。跟着水面亮起的纹路左右引导莲灯，两岸各点一组，最后回到河心。灯偏离路线时会撞水回摆，转向后还能接着走。
5. 点「转台」或按 Tab，从侧后方观察光路与两只影偶的位置。

## 本地构建和验证

在具备 JDK 17、Android SDK 35、PICO Spatial SDK 6.3.4 的环境下，设置 ANDROID_HOME 指向 SDK 并在仓库根目录执行。首次构建需要下载依赖，离线缓存齐全可加 --offline。

```sh
./gradlew assembleRelease :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

云打包由仓库根目录生成单一未签名 Release APK，交由 Vibe Lab 签名。仓库不包含签名密钥或本机路径配置。手动安装时需要另行签名。模拟器用 Debug APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。`tools/verify-emulator.py` 使用虚拟键盘验证开场、护珠、落珠、重试、稳住接珠、灯撞岸和完整灯路。用 `PICO_EMULATOR_DIR` 指定含 system-images 和 skills 的模拟器目录，用 `PICO_VERIFY_SERIAL` 选择已启动的模拟器，用 `PICO_VERIFY_EVIDENCE` 设置录屏和日志路径。加 `--hand-opening` 会通过启用控制的模拟器测试服务，对开场注入注视和捏拉动作，再用虚拟键盘跑余下流程。加 `--spatial` 可在送灯后转至侧后方。回放视频的音轨用应用自身的音效文件按日志时间合成。

Space Pro 上仍需验证真实手势、接珠手感与帧率。

## 龙偶造型

练习和重演时沿用 `DragonDesign.kt` 的皮影轮廓。青龙出幕镜头使用单视角深度网格，保留 ImageGen 原画的旧漆、鬃毛和眼睛细节，适合近正面观察。接珠后的近景使用 `DragonSculpture.kt` 的可动立体龙偶，鳞片、腹甲、龙角和下颌都有独立的网格，颈部、下颌和眼睑随动作变化。运行时使用的出幕颜色与深度资源分别为 `app/src/main/assets/dragon-opening-color.png` 和 `dragon-opening-depth.dat`。

> Original character design sheet for one striking traditional Chinese long dragon as a real hand-cut and dyed leather shadow puppet, shown extremely clearly in a single right-facing side profile on a flat warm ivory silk background. Single hero fills the wide landscape frame composition, entire head, body and tail readable. Adult regal dragon, slender S-curve body, lean lizard/horse-like head and long level snout, subtly narrowed almond eye of amber under a pronounced brow, tapered swept branching bronze antlers, long fine orbital whiskers, three or four sharp layered streamers of mane, restrained small claws, patterned scales, dark jade and oxidation green with russet leather edges and warm old gold incised lines, late imperial Chinese artisan material quality. Antique yet vivid, competent brush/detail painting, intricate incised texture inside a strong legible silhouette, maintain balanced breathing space and beautiful shapes. An object physically 3 mm thick, with subtle side highlights and tiny rivets at appropriate places. No goofy eyes, no cute baby proportions, no generic cartoon mouth, no anime, no neon, no wings, no coin or pearl, no separate other objects, no frame, no text, no captions. Concept reference for 3D rebuild, never a screenshot or UI.

## 绢幕素材

`app/src/main/assets/stage-silk.jpg` 与 `app/src/main/assets/stage-river.jpg` 由内置 ImageGen 创建并压缩为 JPEG。

> Create ONE original production texture for the illuminated stretched silk scenery of a Chinese shadow-puppet XR game called 借影成戏. This is a 2:1 ultra-wide background plate, straight on, edge-to-edge, texture with no mockup, no frame, absolutely no characters, no dragons, no letters, no signatures, no UI. Top 65 percent is a quiet, low-contrast light warm cream-amber silk field with distinctive very fine natural warp and weft, handling marks near corners and a very subtle round moon at x=72%, y=23%. Keep central 60 percent and left-middle serene and luminous so dark moving gameplay silhouettes will read. The bottom third holds beautifully detailed Chinese blue-green shanshui scenery, a receding river, yellow sandstone shore, dark moss-teal carved rocky ridges concentrated in lower right, tiny reeds on far edges. Build 3–4 receding depth planes with a wash of mist and glimmer of lamp light from behind. Qing-inspired artisan stage scenery, restrained mineral pigments, authentic ink-bloom, hand-brushed edges, faint golden fibers, flowing asymmetry, cinematic but legible, timeless artisan quality, high-resolution authentic macro silk feel. As an in-game asset rather than a full concept scene, the whole image is exactly the flat, edge-to-edge painted silk plane; do not add theatrical objects, drapes, actors, overhead scenery, or shadows cast by furniture.

> Create a single original 3D video game BASE COLOR texture for the surface of a Chinese painted-silk miniature river at twilight. Output square 1:1 edge-to-edge texture, orthographic overhead view looking DIRECTLY down onto water. Entire frame is moving water; no horizon, no riverbanks, no stones, no trees, no objects, no boats, no text, no margins, no borders. Colors deep midnight indigo-green, attractive mineral jade, wisps of muted pale jade foam, hints of amber reflected lanterns in broken glints. Thin wind ruffles appear as lots of short crosswise hand painted irregular elongated crescent strokes scattered across several scales, NOT parallel long lines. Organic soft pigment mixing and rippling darker transparent pools, mineral-paint scattering, subtle strokes of reflected warmth where the water flattens. High-end perception like a textured shanshui painting on warm silk mixed with understated cinematographic lighting, deep contrast with readability, no overexposure, no perfectly repeating pattern, no obvious tiling, no straight road-like or lengthwise streaks, no tropical beach colors. Readable from an oblique angle when mapped onto real 3D geometry. Do not use existing art or intellectual property.

`app/src/main/assets/river-stone.jpg` 与 `app/src/main/assets/puppet-hide.jpg` 分别是河岸和龙偶的内置 ImageGen 底色贴图。

> Generate a square PBR diffuse base-color texture image for a 3D miniature mountain river diorama. Flat evenly lit edge-to-edge macro scan of weathered wet slate and grey-green sandstone from a riverbank, with fine broken diagonal strata, tight hairline cracks, small fragmented charcoal plates, some muted moss and pale quartz flecks. Gray, charcoal, subdued green and a little ochre. Have lots of closely spaced photoreal naturally varying detail visible when viewed at a few feet. Materials physically plausible, from an actual handbuilt artisan model landscape or real stone. No compositional focal point, no background, no sky, no loose distinct centered objects, no frame, no words, no shadows cast on it, no strong directional lighting. This fills the whole image as a texture to map across an existing low-poly mesh. Original.

> One square photoreal production BASE COLOR macro texture for traditional thin translucent cowhide cut-sheet shadow theatre puppetry. Fill the entire image with plain uncolored, pale warm straw and ivory textured parchment, real mottled translucent leather with fine fiber grain, scattered faint pores, very subtle worn dark speckles and nuanced light irregularities. High-key mid-light neutral base-color texture designed to be multiplied by dark green pigment in a 3D material, even diffuse frontal illumination, tactile yet no strong directionality. No recognizable scene, no cut silhouettes, no objects, no writing, no stamp, no illustration, no border. Original.
