using System;
using System.Collections;
using System.Globalization;
using System.IO;
using UnityEngine;
using static ShadowTheatre.ShadowPlay;

namespace ShadowTheatre
{
    public sealed class BorrowedShadowGame : MonoBehaviour
    {
        [SerializeField] private ShadowPreview stage;
        [SerializeField] private ShadowRiver river;
        [SerializeField] private Transform red, redShadow, blueHalo, redHalo;
        [SerializeField] private GameObject backing, guidance;
        [SerializeField] private AudioSource sounds;
        private ShadowPlay play;
        private readonly AudioClip[] clips = new AudioClip[Enum.GetValues(typeof(Cue)).Length];
        private TextMesh chapter, hint, status;
        private float clock, accumulator;
        private bool proof, won;
        private string proofPath;
        private int proofFrames;
        private bool heardRetry, heardCatch;
        private RenderTexture captureSurface;
        private Texture2D captureImage;

        public static BorrowedShadowGame CreateInScene()
        {
            var visual = ShadowPreview.CreateInScene();
            visual.enabled = false;
            var controller = visual.gameObject.AddComponent<BorrowedShadowGame>();
            controller.stage = visual;
            Transform root = visual.transform;
            Mesh model = visual.BlueDragon.GetComponent<MeshFilter>().sharedMesh;
            var amber = ShadowPreview.StageMaterial("Oxide red lacquer", "#F0C7B1", Resources.Load<Texture2D>("DragonLook"));
            amber.SetFloat("_Cutoff", .34f);
            amber.SetFloat("_Crimson", .79f);
            controller.red = ShadowPreview.Surface(root, "Red dragon", model, amber).transform;
            controller.redShadow = ShadowPreview.Surface(root, "Red dragon shadow", model,
                visual.Projection.GetComponent<MeshRenderer>().sharedMaterial).transform;

            var backing = ShadowPreview.StageMaterial("Silk for the duet", "#B39269", Resources.Load<Texture2D>("PaintedSilk"));
            backing.SetFloat("_Vignette", .70f);
            controller.backing = ShadowPreview.Quad(root, "Duet silk screen", 2.92f, 1.77f, new Vector3(0f, .025f, .012f), backing);
            controller.river = ShadowRiver.Create(root);

            var halo = new Material(Shader.Find("Shadow Theatre/Water Marker")) { name = "Pearl alignment guide" };
            halo.SetColor("_Color", new Color(1f, .76f, .31f, .81f));
            var teal = new Material(halo) { name = "Red dragon alignment guide" };
            teal.SetColor("_Color", new Color(.57f, .91f, .82f, .78f));
            controller.guidance = new GameObject("Handoff guide");
            controller.guidance.transform.SetParent(root, false);
            controller.blueHalo = ShadowPreview.Quad(controller.guidance.transform, "Pearl grip", .13f, .13f, Vector3.zero, halo).transform;
            controller.redHalo = ShadowPreview.Quad(controller.guidance.transform, "Receiving grip", .16f, .16f, Vector3.zero, teal).transform;

            controller.sounds = controller.gameObject.AddComponent<AudioSource>();
            controller.sounds.playOnAwake = false;
            visual.ShowReference(0f);
            controller.backing.SetActive(false);
            controller.guidance.SetActive(false);
            controller.red.gameObject.SetActive(false);
            controller.redShadow.gameObject.SetActive(false);
            return controller;
        }

        private void Start()
        {
            LoadCues();
            MakeHud();
            ResetRound();
            string[] args = Environment.GetCommandLineArgs();
            int location = Array.IndexOf(args, "-shadowGameProof");
            if (location >= 0 && location + 1 < args.Length)
            {
                proof = true;
                proofPath = args[location + 1];
                Directory.CreateDirectory(proofPath);
                File.WriteAllText(Path.Combine(proofPath, "cues.csv"), "");
                captureSurface = new RenderTexture(1120, 630, 24, RenderTextureFormat.ARGB32);
                captureImage = new Texture2D(1120, 630, TextureFormat.RGB24, false);
                StartCoroutine(CompletePlaythrough());
            }
        }

        private void Update()
        {
            if (proof) return;
            if (Input.GetKeyDown(KeyCode.Space)) play.Advance();
            if (Input.GetKeyDown(KeyCode.R) && (won || play.Scene == Phase.Curtain)) ResetRound();
            Vector3 input = new(
                KeyAxis(KeyCode.A, KeyCode.LeftArrow, KeyCode.D, KeyCode.RightArrow) * .63f,
                KeyAxis(KeyCode.UpArrow, KeyCode.None, KeyCode.DownArrow, KeyCode.None) * .46f,
                KeyAxis(KeyCode.W, KeyCode.None, KeyCode.S, KeyCode.None) * .48f);
            if (Input.GetKey(KeyCode.LeftShift)) input *= .46f;
            accumulator = Mathf.Min(accumulator + Time.unscaledDeltaTime, .15f);
            while (accumulator >= Step)
            {
                Simulate(input * Step);
                accumulator -= Step;
            }
            DrawStage();
        }

        private static float KeyAxis(KeyCode negative, KeyCode alternateNegative, KeyCode positive, KeyCode alternatePositive) =>
            (Input.GetKey(positive) || Input.GetKey(alternatePositive) ? 1f : 0f) -
            (Input.GetKey(negative) || Input.GetKey(alternateNegative) ? 1f : 0f);

        private void ResetRound()
        {
            play = new ShadowPlay(Signal);
            clock = accumulator = 0f;
            won = false;
            DrawStage();
        }

        private void Simulate(Vector3 step)
        {
            if (step.sqrMagnitude > .0000001f) play.Move(step);
            play.Tick();
            clock += Step;
        }

        private void DrawStage()
        {
            Phase scene = play.Scene;
            bool onWater = scene == Phase.Caught && play.Effect >= .90f;
            bool duet = scene >= Phase.Recording && !onWater;
            backing.SetActive(duet);
            river.gameObject.SetActive(onWater);
            stage.Theatre.SetActive(!onWater);
            red.gameObject.SetActive(duet && scene >= Phase.Playing);
            redShadow.gameObject.SetActive(red.gameObject.activeSelf);
            guidance.SetActive(scene == Phase.Playing && play.Handoff);

            if (scene < Phase.Recording)
            {
                stage.ShowReference(play.Opening);
                if (scene == Phase.Ready)
                {
                    var sway = new Vector3((play.Blue.x - .226f) * 2.7f, (.530f - play.Blue.y) * 1.3f, 0f);
                    sway += new Vector3(-.14f * play.Sneeze, .052f * play.Sneeze, 0f);
                    stage.BlueDragon.localPosition += sway;
                    stage.Pearl.position += sway;
                    stage.BlueDragon.localRotation *= Quaternion.Euler(0f, 6f * play.Look, -10f * play.Sneeze);
                }
            }
            else
            {
                stage.BlueDragon.gameObject.SetActive(duet);
                stage.Projection.gameObject.SetActive(duet);
                stage.Pearl.gameObject.SetActive(duet && !(scene == Phase.Missed && play.Effect > .62f));
                if (duet) PlayDuet();
                if (onWater) river.Show(play.River, clock);
            }
            DrawHud();
        }

        private void PlayDuet()
        {
            Vector2 blue = play.BlueMark;
            Vector2 crimson = play.RedMark;
            float defeated = play.Scene == Phase.Caught ? Mathf.Sin(play.Effect * 17f) * Mathf.Exp(-7f * play.Effect) : 0f;
            SetPuppet(stage.BlueDragon, blue, play.Blue.z, 1, 8f * play.Guard + 6f * defeated);
            SetPuppet(red, crimson, play.Red.z, -1, -9f * defeated);
            FlattenShadow(stage.Projection, stage.BlueDragon, 1);
            FlattenShadow(redShadow, red, -1);
            stage.Pearl.position = World(play.Pearl, -.58f);
            stage.Pearl.localScale = Vector3.one * .071f;
            blueHalo.position = World(blue, -.63f);
            redHalo.position = World(crimson, -.65f);
            float radius = Mathf.Lerp(.17f, .085f, play.Clasp);
            redHalo.localScale = new Vector3(radius, radius, 1f);
        }

        private static Vector3 World(Vector2 mark, float z) => new((mark.x - .5f) * 2.56f, (.53f - mark.y) * 1.32f + .04f, z);

        private static void SetPuppet(Transform model, Vector2 mark, float depth, int facing, float tilt)
        {
            float size = Mathf.Clamp(.45f / depth, .38f, .58f);
            model.localPosition = World(mark, -.25f + (depth - 1f) * .24f);
            model.localScale = new Vector3(size * facing, size, size * .75f);
            model.localRotation = Quaternion.Euler(0f, facing * -6f, tilt);
        }

        private static void FlattenShadow(Transform shadow, Transform model, int facing)
        {
            Vector3 position = model.localPosition;
            shadow.localPosition = new Vector3(position.x - .043f, position.y - .025f, -.010f);
            shadow.localScale = new Vector3(.40f * facing, .40f, .001f);
            shadow.localRotation = Quaternion.identity;
        }

        private void MakeHud()
        {
            Font body = Font.CreateDynamicFontFromOSFont(new[] { "PingFang SC", "Arial Unicode MS" }, 48);
            Font serif = Font.CreateDynamicFontFromOSFont(new[] { "Songti SC", "PingFang SC" }, 62);
            chapter = Text("Chapter cue", serif, new Vector3(-1.42f, .79f, -.92f), .044f, 48, TextAnchor.UpperLeft,
                new Color(1f, .90f, .72f));
            hint = Text("Control cue", body, new Vector3(-1.42f, -.72f, -.92f), .030f, 43, TextAnchor.UpperLeft,
                new Color(.99f, .89f, .73f));
            status = Text("Timer and score", body, new Vector3(1.42f, .77f, -.92f), .031f, 42, TextAnchor.UpperRight,
                new Color(.99f, .89f, .73f));
        }

        private TextMesh Text(string label, Font typeface, Vector3 position, float scale, int pixels, TextAnchor anchor, Color colour)
        {
            var text = new GameObject(label).AddComponent<TextMesh>();
            text.transform.SetParent(transform, false);
            text.transform.localPosition = position;
            text.font = typeface;
            if (typeface != null) text.GetComponent<MeshRenderer>().sharedMaterial = typeface.material;
            text.color = colour;
            text.characterSize = scale;
            text.fontSize = pixels;
            text.anchor = anchor;
            text.alignment = anchor == TextAnchor.UpperRight ? TextAlignment.Right : TextAlignment.Left;
            return text;
        }

        private void DrawHud()
        {
            string label, instruction, meter = "";
            switch (play.Scene)
            {
                case Phase.Curtain:
                    label = "借影成戏";
                    instruction = "空格  ·  引青龙出幕";
                    break;
                case Phase.Entrance:
                    label = "借影";
                    instruction = "";
                    break;
                case Phase.Ready:
                    label = "青龙出幕";
                    instruction = play.IntroPlayed ? "空格  ·  录下青龙的走位" : "A / D  ·  引它转头，再停一拍";
                    break;
                case Phase.Recording:
                    label = "排青龙";
                    instruction = "A / D  左右    ↑ / ↓  高低    W / S  离幕";
                    meter = play.Remaining.ToString("0.0", CultureInfo.InvariantCulture) + " 秒";
                    break;
                case Phase.Saved:
                    label = "影已留下";
                    instruction = "空格  ·  重演青龙   你来操纵赤龙";
                    break;
                case Phase.Playing:
                    label = "双龙戏珠";
                    instruction = !play.Handoff ? "跟上影子，等青龙松开护珠" :
                        play.Gap <= NearDistance ? "对齐两个光圈，停稳半拍" : "A / D  左右    ↑ / ↓  高低    W / S  调深度";
                    meter = play.Remaining.ToString("0.0", CultureInfo.InvariantCulture) + " 秒";
                    break;
                case Phase.Missed:
                    label = "珠落了";
                    instruction = "空格  ·  回到交接前两秒   青龙的走位保留";
                    break;
                default:
                    label = won ? "河灯靠岸" : play.Effect < .90f ? "接住了" : "送河灯";
                    instruction = won ? "R  ·  从借影重新开始" : play.Effect < .9f ? "" :
                        "A / D  ·  顺着亮圈引灯   两岸各点亮一盏，再回河心";
                    if (play.Effect >= .90f) meter = play.River.Gate + " / 3";
                    break;
            }
            if (chapter.text != label) chapter.text = label;
            if (hint.text != instruction) hint.text = instruction;
            if (status.text != meter) status.text = meter;
        }

        private void LoadCues()
        {
            foreach (Cue cue in Enum.GetValues(typeof(Cue)))
            {
                string name = cue switch {
                    Cue.Borrow => "near", Cue.Sneeze => "sneeze", Cue.Lock => "clasp", Cue.Drop => "drop",
                    Cue.Catch => "gong", Cue.Harbour => "gong", Cue.Bank => "bank", Cue.Lantern => "lantern",
                    _ => "tap"
                };
                clips[(int)cue] = Resources.Load<AudioClip>("Cues/" + name);
            }
        }

        private void Signal(Cue cue)
        {
            if (cue == Cue.Harbour) won = true;
            if (cue == Cue.Catch) heardCatch = true;
            if (cue == Cue.Retry) heardRetry = true;
            if (clips[(int)cue] != null) sounds.PlayOneShot(clips[(int)cue], .83f);
            Debug.Log($"Borrowed Shadow cue={cue} time={clock:0.000}");
            if (proof)
                File.AppendAllText(Path.Combine(proofPath, "cues.csv"), $"{clock.ToString("0.000", CultureInfo.InvariantCulture)},{cue}\n");
        }

        private IEnumerator CompletePlaythrough()
        {
            yield return Demo(24);
            play.Advance();
            yield return Demo(90);
            yield return Demo(24, new Vector3(.155f, 0f, 0f));
            yield return Demo(58);
            yield return Demo(24, new Vector3(-.155f, 0f, 0f));
            play.Advance();
            yield return Demo(12);
            yield return Demo(52, new Vector3(.14f, -.068f, 0f));
            yield return Demo(249);
            play.Advance();
            yield return Demo(52, new Vector3(-.28f, -.095f, 0f));
            yield return Demo(100, new Vector3(-.085f, 0f, 0f));
            yield return Demo(161);
            if (play.Scene != Phase.Missed) throw new InvalidOperationException("The replay missed-path check did not run.");
            yield return Demo(62);
            play.Advance();
            Vector2 target = ShadowPlay.Project(new Vector3(.366f, .462f, 1f));
            Vector3 receive = new(.5f + (target.x - .5f) * .89f, .5f + (target.y - .5f) * .89f, .89f);
            yield return Demo(34, receive - play.Red);
            yield return Demo(82);
            if (!heardRetry || !heardCatch || play.Scene != Phase.Caught)
                throw new InvalidOperationException("Retry/catch verification did not reach Caught.");
            yield return Demo(39, Vector3.right * -.18f * play.River.Target);
            yield return Demo(30);
            for (int gate = 0; gate < 3; ++gate)
            {
                float end = play.River.Target * .144f;
                yield return Demo(38, Vector3.right * (end - play.River.Aim) * 2f);
                yield return Demo(46);
                if (play.River.Gate != gate + 1)
                    throw new InvalidOperationException($"Lantern gate {gate + 1} did not clear.");
            }
            yield return Demo(124);
            if (!won || play.River.Lights != 7)
                throw new InvalidOperationException("The final harbour was not reached with all lights lit.");
            Debug.Log($"Full playthrough passed: recorded {TakeTicks} ticks, retry {play.Retries}, lights {play.River.Lights}, {proofFrames} rendered frames.");
            Application.Quit();
        }

        private IEnumerator Demo(int ticks, Vector3 movement = default)
        {
            for (int t = 0; t < ticks; ++t)
            {
                Simulate(movement / ticks);
                if (Mathf.RoundToInt(clock / Step) % 3 != 0) continue;
                DrawStage();
                CaptureFrame();
                if (proofFrames % 10 == 0) yield return null;
            }
        }

        private void CaptureFrame()
        {
            Camera view = stage.StageCamera;
            RenderTexture previous = RenderTexture.active;
            RenderTexture target = view.targetTexture;
            float aspect = view.aspect;
            view.targetTexture = captureSurface;
            view.aspect = 1120f / 630f;
            view.Render();
            RenderTexture.active = captureSurface;
            captureImage.ReadPixels(new Rect(0, 0, 1120, 630), 0, 0);
            captureImage.Apply();
            File.WriteAllBytes(Path.Combine(proofPath, $"{proofFrames++:D5}.jpg"), captureImage.EncodeToJPG(88));
            view.targetTexture = target;
            view.aspect = aspect;
            RenderTexture.active = previous;
        }
    }
}
