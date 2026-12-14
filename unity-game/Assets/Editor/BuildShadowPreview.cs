using System;
using System.Collections.Generic;
using System.IO;
using ShadowTheatre;
using UnityEditor;
using UnityEditor.Build.Reporting;
using UnityEditor.SceneManagement;
using UnityEngine;

public static class BuildShadowPreview
{
    private const string ScenePath = "Assets/Scenes/BorrowedShadowGame.unity";
    private const string Generated = "Assets/Scenes/Generated";

    public static void OpenForReview()
    {
        var scene = EditorSceneManager.OpenScene(ScenePath);
        Debug.Log($"Unity Editor review opened {scene.path}");
        EditorApplication.delayCall += () =>
        {
            EditorApplication.ExecuteMenuItem("Window/General/Game");
            EditorApplication.EnterPlaymode();
        };
    }

    public static void Build()
    {
        string[] arguments = Environment.GetCommandLineArgs();
        int option = Array.IndexOf(arguments, "-shadowApp");
        if (option < 0 || option + 1 >= arguments.Length)
            throw new ArgumentException("Provide -shadowApp /absolute/path.app");

        EditorSettings.serializationMode = SerializationMode.ForceText;
        PlayerSettings.companyName = "Xiangnuan";
        PlayerSettings.productName = "Borrowed Shadow";
        PlayerSettings.colorSpace = ColorSpace.Linear;
        PlayerSettings.defaultScreenWidth = 1440;
        PlayerSettings.defaultScreenHeight = 810;
        PlayerSettings.fullScreenMode = FullScreenMode.Windowed;
        PlayerSettings.runInBackground = true;
        PlayerSettings.SetApplicationIdentifier(UnityEditor.Build.NamedBuildTarget.Standalone, "com.xiangnuan.borrowedshadow.game");

        var importer = (TextureImporter)AssetImporter.GetAtPath("Assets/Resources/DragonLook.png");
        importer.textureCompression = TextureImporterCompression.Uncompressed;
        importer.alphaIsTransparency = true;
        importer.wrapMode = TextureWrapMode.Clamp;
        importer.maxTextureSize = 2048;
        importer.npotScale = TextureImporterNPOTScale.None;
        importer.SaveAndReimport();

        var scene = EditorSceneManager.NewScene(NewSceneSetup.EmptyScene, NewSceneMode.Single);
        BorrowedShadowGame preview = BorrowedShadowGame.CreateInScene();
        if (!AssetDatabase.IsValidFolder(Generated))
            AssetDatabase.CreateFolder("Assets/Scenes", "Generated");
        var saved = new HashSet<UnityEngine.Object>();
        foreach (MeshFilter filter in preview.GetComponentsInChildren<MeshFilter>(true))
            Persist(filter.sharedMesh, saved, "asset");
        foreach (Renderer renderer in preview.GetComponentsInChildren<Renderer>(true))
            Persist(renderer.sharedMaterial, saved, "mat");
        if (!EditorSceneManager.SaveScene(scene, ScenePath))
            throw new IOException("Unable to save " + ScenePath);
        EditorBuildSettings.scenes = new[] { new EditorBuildSettingsScene(ScenePath, true) };
        AssetDatabase.SaveAssets();

        string playerPath = arguments[option + 1];
        Directory.CreateDirectory(Path.GetDirectoryName(playerPath));
        BuildReport report = BuildPipeline.BuildPlayer(new BuildPlayerOptions
        {
            scenes = new[] { ScenePath },
            locationPathName = playerPath,
            target = BuildTarget.StandaloneOSX,
            options = BuildOptions.StrictMode
        });
        if (report.summary.result != BuildResult.Succeeded)
            throw new InvalidOperationException($"Unity build: {report.summary.result}, {report.summary.totalErrors} errors");
        Debug.Log($"Unity preview built at {report.summary.outputPath}, {report.summary.totalSize} bytes");
    }

    private static void Persist(UnityEngine.Object asset, HashSet<UnityEngine.Object> saved, string extension)
    {
        if (asset == null || EditorUtility.IsPersistent(asset) || !saved.Add(asset))
            return;
        string filename = string.Join("_", asset.name.Split(Path.GetInvalidFileNameChars()));
        string location = Generated + "/" + filename + "." + extension;
        AssetDatabase.CreateAsset(asset, location);
    }
}
