# 借影成戏 · Unity 预览版

这里是《借影成戏》的 macOS 预览工程。PICO Spatial 比赛提交版本在 [main](https://github.com/xiangnuans/borrowed-shadow/tree/main)，请勿将本分支作为云打包源。

用 Unity 6000.3.30f1 打开工程根目录，加载 `Assets/Scenes/BorrowedShadowGame.unity`，点击 Play。空格推进，方向键控制上下左右，W / S 改变深度，左 Shift 慢移，开幕或完成后按 R 复位。

在 macOS 上从干净的检出目录构建，先把 UNITY 设为编辑器可执行文件路径。此命令会重新序列化场景。

```sh
"$UNITY" -batchmode -nographics -quit -projectPath "$PWD" -executeMethod BuildShadowPreview.Build -shadowApp "$PWD/Builds/BorrowedShadow.app" -logFile "$PWD/Build.log"
```

当前目标为 StandaloneOSX。龙偶出幕和绢幕使用 AI 辅助创作的美术素材，交互和动画由游戏逻辑驱动。此版本未接入 PICO Unity SDK。
