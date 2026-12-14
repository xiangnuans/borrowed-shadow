using System;
using System.Buffers.Binary;
using System.Collections;
using System.IO;
using UnityEngine;

namespace ShadowTheatre
{
    public sealed class ShadowPreview : MonoBehaviour
    {
        [SerializeField] private Camera viewCamera;
        [SerializeField] private Transform dragon;
        [SerializeField] private Transform shadow;
        [SerializeField] private Transform pearl;
        [SerializeField] private Transform reconstruction;
        [SerializeField] private GameObject theatre;
        private const float Duration = 2.4f;
        private float elapsed;
        private float yaw;
        private float pitch;
        private bool reviewVolume;
        private Vector2 lastPointer;
        private GUIStyle helpStyle;

        internal Camera StageCamera => viewCamera;
        internal Transform BlueDragon => dragon;
        internal Transform Projection => shadow;
        internal Transform Pearl => pearl;
        internal GameObject Theatre => theatre;

        private void Start()
        {
            ShowReference(0f);
            string[] options = Environment.GetCommandLineArgs();
            int proof = Array.IndexOf(options, "-shadowPreviewEvidence");
            if (proof >= 0 && proof + 1 < options.Length)
            {
                StartCoroutine(CaptureProof(options[proof + 1]));
            }
        }

        private void Update()
        {
            if (Input.GetKeyDown(KeyCode.Space) || Input.GetKeyDown(KeyCode.R))
            {
                SwitchView(false);
                elapsed = 0f;
            }
            if (Input.GetKeyDown(KeyCode.M))
                SwitchView(!reviewVolume);

            if (Input.GetMouseButtonDown(0))
                lastPointer = Input.mousePosition;
            if (Input.GetMouseButton(0))
            {
                Vector2 current = Input.mousePosition;
                Vector2 delta = current - lastPointer;
                yaw += delta.x * .19f;
                pitch -= delta.y * .16f;
                lastPointer = current;
            }
            yaw += Input.GetAxisRaw("Horizontal") * Time.unscaledDeltaTime * 58f;
            if (reviewVolume)
            {
                ShowVolume(yaw, Mathf.Clamp(pitch, -65f, 65f));
            }
            else
            {
                yaw = Mathf.Clamp(yaw, -13f, 13f);
                pitch = Mathf.Clamp(pitch, -8f, 8f);
                elapsed += Time.unscaledDeltaTime;
                ShowReference(Mathf.Clamp01(elapsed / Duration));
            }
        }

        private void SwitchView(bool showVolume)
        {
            reviewVolume = showVolume;
            yaw = 0f;
            pitch = 0f;
            if (showVolume) ShowVolume(0f, 0f);
            else ShowReference(Mathf.Clamp01(elapsed / Duration));
        }

        private void OnGUI()
        {
            helpStyle ??= new GUIStyle(GUI.skin.label)
            {
                fontSize = 13,
                alignment = TextAnchor.MiddleCenter,
                normal = { textColor = new Color(.83f, .74f, .61f, .86f) }
            };
            string keys = reviewVolume ? "DRAG  Orbit reconstruction     M  Return to stage" :
                "SPACE  Replay     DRAG  Look around     M  Inspect reconstruction";
            GUI.Label(new Rect(0f, Screen.height - 35f, Screen.width, 25f), keys, helpStyle);
        }

        public void ShowReference(float amount)
        {
            float travel = Mathf.SmoothStep(0f, 1f, Mathf.InverseLerp(.19f, .93f, amount));
            bool appeared = amount > .23f;
            theatre.SetActive(true);
            shadow.gameObject.SetActive(true);
            reconstruction.gameObject.SetActive(false);
            dragon.gameObject.SetActive(appeared);
            pearl.gameObject.SetActive(appeared);
            View(new Color(.032f, .021f, .015f), 1.03f);
            shadow.localPosition = new Vector3(.14f + .12f * travel, -.055f, -.008f);
            float echo = Mathf.Lerp(.76f, .69f, travel);
            shadow.localScale = new Vector3(echo, echo, .001f);
            dragon.localPosition = new Vector3(.27f + .92f * travel, -.12f + .12f * travel, -.04f - .67f * travel);
            float revealSize = Mathf.Lerp(.70f, 1f, travel);
            dragon.localScale = new Vector3(revealSize, revealSize, Mathf.Lerp(.11f, 1f, travel));
            dragon.localRotation = Quaternion.Euler(pitch, -5f * travel + yaw, Mathf.Lerp(-3.5f, 1.2f, travel));
            pearl.position = dragon.TransformPoint(new Vector3(.026f, -.027f, -.035f));
            pearl.localScale = Vector3.one * Mathf.Lerp(.044f, .081f, travel);
        }

        private void ShowVolume(float angle, float elevation)
        {
            theatre.SetActive(false);
            dragon.gameObject.SetActive(false);
            shadow.gameObject.SetActive(false);
            pearl.gameObject.SetActive(false);
            reconstruction.gameObject.SetActive(true);
            reconstruction.localRotation = Quaternion.Euler(elevation, angle, 0f);
            View(new Color(.059f, .064f, .060f), 1.05f);
        }

        private void View(Color background, float framing)
        {
            viewCamera.backgroundColor = background;
            viewCamera.orthographicSize = framing;
        }

        private IEnumerator CaptureProof(string path)
        {
            yield return new WaitForSecondsRealtime(Duration + .3f);
            if (!dragon.gameObject.activeSelf || elapsed < Duration)
            {
                Debug.LogError("The opening did not finish in the running preview.");
                Application.Quit(1);
                yield break;
            }
            enabled = false;
            Directory.CreateDirectory(path);
            ShowReference(0f);
            Capture(path, "curtain.png");
            ShowReference(1f);
            Capture(path, "opening.png");
            yaw = 12f;
            ShowReference(1f);
            Capture(path, "opening-angle.png");
            SwitchView(true);
            ShowVolume(42f, -10f);
            Capture(path, "volume-angle.png");
            ShowVolume(159f, 5f);
            Capture(path, "volume-reverse.png");
            Debug.Log("Shadow preview stood up, rendered five player frames, and exited.");
            Application.Quit();
        }

        private void Capture(string path, string file)
        {
            const int width = 1600;
            const int height = 900;
            RenderTexture target = RenderTexture.GetTemporary(width, height, 24, RenderTextureFormat.ARGB32);
            RenderTexture previous = RenderTexture.active;
            RenderTexture previousTarget = viewCamera.targetTexture;
            float previousAspect = viewCamera.aspect;
            viewCamera.targetTexture = target;
            viewCamera.aspect = (float)width / height;
            viewCamera.Render();
            RenderTexture.active = target;
            var picture = new Texture2D(width, height, TextureFormat.RGB24, false);
            picture.ReadPixels(new Rect(0, 0, width, height), 0, 0);
            picture.Apply();
            File.WriteAllBytes(Path.Combine(path, file), picture.EncodeToPNG());
            Destroy(picture);
            viewCamera.targetTexture = previousTarget;
            viewCamera.aspect = previousAspect;
            RenderTexture.active = previous;
            RenderTexture.ReleaseTemporary(target);
        }

        public static ShadowPreview CreateInScene()
        {
            var preview = new GameObject("Borrowed Shadow").AddComponent<ShadowPreview>();
            Transform root = preview.transform;
            var camera = new GameObject("Preview Camera").AddComponent<Camera>();
            camera.transform.SetParent(root, false);
            camera.transform.localPosition = new Vector3(0f, .035f, -5f);
            camera.orthographic = true;
            camera.clearFlags = CameraClearFlags.SolidColor;
            camera.nearClipPlane = .05f;
            preview.viewCamera = camera;

            var texture = Resources.Load<Texture2D>("DragonLook");
            Mesh relief = ReadMesh("DragonRelief", false);
            var painted = StageMaterial("Reference colour", "#FFFFFF", texture);
            painted.SetFloat("_Cutoff", .34f);
            var projection = StageMaterial("Dyed shadow", "#1D1612", texture);
            projection.SetFloat("_Cutoff", .42f);
            projection.SetFloat("_Pigment", 1f);
            preview.dragon = Surface(root, "Emerging dragon · reference depth", relief, painted).transform;
            preview.shadow = Surface(root, "Shadow on silk", relief, projection).transform;
            preview.reconstruction = Surface(root, "Reconstruction · study mesh",
                ReadMesh("DragonVolume", true), new Material(Shader.Find("Shadow Theatre/Reconstruction"))
                { name = "Reconstructed vertex colours" }).transform;

            var sphere = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            sphere.name = "Pearl";
            sphere.transform.SetParent(root, false);
            sphere.GetComponent<MeshRenderer>().sharedMaterial = StageMaterial("Pearl glow", "#FFE0A2");
            preview.pearl = sphere.transform;

            var stage = new GameObject("Theatre");
            stage.transform.SetParent(root, false);
            preview.theatre = stage;
            var screen = StageMaterial("Backlit painted silk", "#C79766", Resources.Load<Texture2D>("PaintedSilk"));
            screen.SetFloat("_Vignette", .72f);
            var curtain = StageMaterial("Warm cloth", "#9E754B", Resources.Load<Texture2D>("CurtainGrain"));
            curtain.SetFloat("_Vignette", .78f);
            var wood = StageMaterial("Smoked rosewood", "#322018", Resources.Load<Texture2D>("CurtainGrain"));
            var edge = StageMaterial("Old brass trim", "#7B5634");
            var chamber = StageMaterial("Theatre interior", "#19130E");
            chamber.SetFloat("_Vignette", .80f);

            Quad(stage.transform, "Dark behind the proscenium", 3.7f, 2.3f, new Vector3(0f, .03f, .7f), chamber);
            Quad(stage.transform, "Silk wing", .42f, 1.95f, new Vector3(-1.52f, .03f, .055f), curtain);
            Quad(stage.transform, "Painted silk", 1.54f, 1.95f, new Vector3(-.58f, .03f, .034f), screen);
            Box(stage.transform, "Left upright", new Vector3(-1.51f, .02f, -.071f), new Vector3(.135f, 2.09f, .16f), wood);
            Box(stage.transform, "Right upright", new Vector3(1.57f, .02f, -.055f), new Vector3(.127f, 2.09f, .16f), wood);
            Box(stage.transform, "Top beam", new Vector3(.01f, .965f, -.061f), new Vector3(3.25f, .095f, .16f), wood);
            Box(stage.transform, "Stage rail", new Vector3(.01f, -.91f, -.065f), new Vector3(3.25f, .07f, .17f), wood);
            Box(stage.transform, "Trim left", new Vector3(-1.444f, .02f, -.153f), new Vector3(.010f, 1.95f, .008f), edge);
            Box(stage.transform, "Trim across the stage", new Vector3(.03f, -.874f, -.15f), new Vector3(2.95f, .008f, .008f), edge);
            preview.ShowReference(1f);
            return preview;
        }

        internal static Material StageMaterial(string label, string pigment, Texture2D texture = null)
        {
            var material = new Material(Shader.Find("Shadow Theatre/Stage Surface")) { name = label };
            if (!ColorUtility.TryParseHtmlString(pigment, out Color color))
                throw new ArgumentException(pigment);
            material.SetColor("_Color", color);
            if (texture != null) material.SetTexture("_MainTex", texture);
            return material;
        }

        internal static GameObject Surface(Transform parent, string label, Mesh mesh, Material material)
        {
            var surface = new GameObject(label);
            surface.transform.SetParent(parent, false);
            surface.AddComponent<MeshFilter>().sharedMesh = mesh;
            surface.AddComponent<MeshRenderer>().sharedMaterial = material;
            return surface;
        }

        private static void Box(Transform parent, string label, Vector3 position, Vector3 size, Material material)
        {
            var box = GameObject.CreatePrimitive(PrimitiveType.Cube);
            box.name = label;
            box.transform.SetParent(parent, false);
            box.transform.localPosition = position;
            box.transform.localScale = size;
            box.GetComponent<MeshRenderer>().sharedMaterial = material;
        }

        internal static GameObject Quad(Transform parent, string label, float width, float height, Vector3 position, Material material)
        {
            var panel = GameObject.CreatePrimitive(PrimitiveType.Quad);
            panel.name = label;
            panel.transform.SetParent(parent, false);
            panel.transform.localPosition = position;
            panel.transform.localScale = new Vector3(width, height, 1f);
            panel.GetComponent<MeshRenderer>().sharedMaterial = material;
            return panel;
        }

        private static Mesh ReadMesh(string asset, bool fullVolume)
        {
            var file = Resources.Load<TextAsset>(asset);
            using var reader = new BinaryReader(new MemoryStream(file.bytes));
            int marker = ReadInt(reader);
            int count = ReadInt(reader);
            int indexCount = ReadInt(reader);
            if (marker != (fullVolume ? 0x44524732 : 0x44524731) || count < 3 || count > 65000 ||
                indexCount < 3 || indexCount % 3 != 0 || indexCount > 390000)
                throw new InvalidDataException(asset);

            var positions = new Vector3[count];
            var uv = fullVolume ? null : new Vector2[count];
            var color = fullVolume ? new Color32[count] : null;
            var indices = new int[indexCount];
            for (int i = 0; i < count; ++i)
            {
                var position = new Vector3(ReadFloat(reader), ReadFloat(reader), ReadFloat(reader));
                positions[i] = fullVolume ? position : new Vector3(position.x, position.y, -position.z) * 9.15f;
                if (fullVolume)
                    color[i] = new Color32(reader.ReadByte(), reader.ReadByte(), reader.ReadByte(), reader.ReadByte());
                else
                    uv[i] = new Vector2(ReadFloat(reader), ReadFloat(reader));
            }
            for (int i = 0; i < indexCount; ++i)
            {
                indices[i] = ReadInt(reader);
                if (indices[i] < 0 || indices[i] >= count)
                    throw new InvalidDataException(asset);
            }
            var mesh = new Mesh { name = asset, vertices = positions, triangles = indices };
            if (fullVolume) mesh.colors32 = color;
            else mesh.uv = uv;
            mesh.RecalculateNormals();
            mesh.RecalculateBounds();
            return mesh;
        }

        private static int ReadInt(BinaryReader reader) => BinaryPrimitives.ReverseEndianness(reader.ReadInt32());
        private static float ReadFloat(BinaryReader reader) => BitConverter.Int32BitsToSingle(ReadInt(reader));
    }
}
