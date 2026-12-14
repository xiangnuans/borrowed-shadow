# 借影成戏 · 雨歇

雨歇是这版青龙的暂用名。主工程使用 Blender 4.5.3 LTS。共 144 帧，24 帧每秒，从远处入场、减速回看、点头收爪。动作是一次性表演，首尾位置不同。

## 看动作

- 在浏览器打开 Yuxie.html，按空格暂停，拖动画面绕看，滚轮缩放。可以拖动底部进度条逐帧检查。
- 点「锁定位置」移除根骨骼的平移，再点「骨架」。从颈部沿背鳍看到尾尖，能看到相位差。点右下角的倍速按钮切换半速和四分之一速。
- 在 Blender 里打开 Yuxie.blend，按空格播放。默认使用带材质颜色的实体视图。F12 可渲染当前帧，数字键盘 0 用于退出相机视角。
- 看骨骼时在大纲里选中「青龙 | Yu Xie」，开启视图叠加并进入姿态模式。需要看穿模型时可在骨架数据的视图显示中打开「在前面」。工程只含网格、材质、关键帧和灯光，不依赖启动脚本或外部贴图。

## 资产组成

| 文件 | 内容 | 使用场景 |
| --- | --- | --- |
| Yuxie.blend | 五组网格、灯棚、镜头、程序材质及一段骨骼表演 | 修改造型、权重与关键帧 |
| Yuxie.glb | 246,090 个三角面，5 个网格，51 个渲染图元 | 近景查看 |
| Yuxie-lite.glb | 63,064 个三角面，1 个网格，2 个渲染图元，顶点色 | 游戏集成与性能评估 |

两个 GLB 含相同的 62 根骨骼和 186 条变换轨道，采用线性蒙皮。Blender 使用保体积变形，程序凹凸、布光、色彩管理和相机动画只保留在主工程里，导入其他引擎时会有差异。轻量版渲染需要保留 COLOR_0。未在头显验证帧率。

- Flight 控制整体入场，Spine.00 至 Spine.27 沿颈部到尾尖顺次传递摆动。
- Head、Jaw、Beard、Brow、Lids、Gaze、Ear、Mane 及两侧各四节 Vibrissa 分开驱动。
- 四条腿分上肢、下肢和掌部。爪趾随掌部联动。鬃毛与须通过动画曲线摆动，没有实时毛发动力学。
- 第 1、49、80、95、119 帧有时间线标记。动画仍可逐段调整。鳞片为分层搭接结构，极端扭转和近距离背视角需再检查穿插。

## 本地复现

从项目根目录运行，以下命令在 evidence/loong 生成文件。把 blender 换成本机 Blender 可执行文件路径。制作脚本会在独立的后台进程中新建场景，请勿在有未保存内容的编辑窗口里执行。

```sh
blender -b --factory-startup -t 5 --python-exit-code 1 -P dragon/atelier.py -- release 139 84
blender -b --factory-startup -t 5 --python-exit-code 1 -P dragon/atelier.py -- lite
blender -b --factory-startup -t 5 --python-exit-code 1 -P dragon/atelier.py -- film 1 145 1 960 3
blender -b --factory-startup -t 2 --python-exit-code 1 -P dragon/validate.py
ffmpeg -framerate 24 -start_number 1 -i evidence/loong/frames/%04d.png -c:v libx264 -pix_fmt yuv420p -crf 16 -movflags +faststart Yuxie.mp4
```

预览页复用 palm/package.json 中的依赖。执行 npm install --prefix palm 后，用下列命令打包和测试。

```sh
export NODE_PATH="$PWD/palm/node_modules"
node dragon/viewer.cjs
node dragon/viewer.cjs lite
node dragon/verify.cjs
node dragon/verify.cjs lite
```

试玩版将轻量 GLB 置于 palm/art/yuxie.glb。palm/arrival.js 替换了捞月后出桥的演出，手掌上的幼龙仍使用前一版网格。光标移动控制回礼阶段的抬头与偏转。Android Spatial 1.3 也从同一份轻量 GLB 播放出桥动作，回礼阶段按时间播放，未移植光标互动。Unity 版本未更新。
