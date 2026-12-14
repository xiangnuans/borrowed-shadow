using UnityEngine;

namespace ShadowTheatre
{
    public sealed class ShadowRiver : MonoBehaviour
    {
        [SerializeField] private Transform boat, route;
        [SerializeField] private MeshRenderer[] bankCandles;
        [SerializeField] private Material litPaper, darkPaper, marker;

        internal static ShadowRiver Create(Transform parent)
        {
            var result = new GameObject("Passage of the river lantern").AddComponent<ShadowRiver>();
            result.transform.SetParent(parent, false);
            Transform river = result.transform;

            var water = ShadowPreview.StageMaterial("Painted water", "#87A098", Resources.Load<Texture2D>("RiverWater"));
            water.SetFloat("_Vignette", .7f);
            water.SetFloat("_Water", .66f);
            ShadowPreview.Quad(river, "Flowing painted river", 3.85f, 2.12f, new Vector3(0f, .04f, .35f), water);

            var rock = ShadowPreview.StageMaterial("Riverbank slate", "#625B4B", Resources.Load<Texture2D>("RiverStone"));
            ShadowPreview.Surface(river, "Western shore", Bank(-1f), rock);
            ShadowPreview.Surface(river, "Eastern shore", Bank(1f), rock);

            result.marker = new Material(Shader.Find("Shadow Theatre/Water Marker")) { name = "Lantern route halo" };
            result.marker.SetColor("_Color", new Color(1f, .76f, .36f, .65f));
            result.route = ShadowPreview.Quad(river, "Next shoreline cue", .49f, .16f, Vector3.zero, result.marker).transform;

            result.litPaper = ShadowPreview.StageMaterial("Lit amber lotus paper", "#FFE0A1");
            result.darkPaper = ShadowPreview.StageMaterial("Unlit copper paper", "#6B4C37");
            var hull = ShadowPreview.StageMaterial("Dark copper base", "#744526");
            Mesh petal = Petals();

            result.bankCandles = new MeshRenderer[3];
            for (int index = 0; index < 3; ++index)
            {
                Transform lamp = Lamp(river, "Shore lamp " + (index + 1), petal, hull, result.darkPaper, out MeshRenderer paper);
                result.bankCandles[index] = paper;
                int side = index - 1;
                lamp.position = Position(side * .46f, .43f + .18f * index, -.017f);
                lamp.localScale = Vector3.one * .80f;
            }

            result.boat = Lamp(river, "Floating lantern", petal, hull, result.litPaper, out _);
            result.gameObject.SetActive(false);
            return result;
        }

        internal void Show(LanternCourse course, float time)
        {
            float aim = course.Aim / .18f * .83f - .035f * course.Target * course.Bump;
            boat.localPosition = Position(aim, course.Progress, -.10f) + Vector3.up * (.012f * Mathf.Sin(4f * time));
            boat.localRotation = Quaternion.Euler(0f, 0f, 12f * course.Bump * Mathf.Sin(22f * time));
            route.gameObject.SetActive(!course.Complete);
            if (!course.Complete)
            {
                route.localPosition = Position(.66f * course.Target, LanternCourse.Marks[course.Gate], .02f);
                float pulse = .91f + .09f * Mathf.Sin(time * 4f);
                route.localScale = new Vector3(.49f * pulse, .16f * pulse, 1f);
            }

            for (int index = 0; index < bankCandles.Length; ++index)
                bankCandles[index].sharedMaterial = (course.Lights & (1 << index)) != 0 ? litPaper : darkPaper;
        }

        private static Vector3 Position(float aim, float progress, float z) => new(
            aim + .16f * Mathf.Sin(5.3f * progress), .78f - 1.43f * progress, z);

        private static Transform Lamp(Transform parent, string label, Mesh petal, Material hull, Material paper,
            out MeshRenderer shade)
        {
            var lamp = new GameObject(label).transform;
            lamp.SetParent(parent, false);
            var baseShape = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            baseShape.name = "Copper cradle";
            baseShape.transform.SetParent(lamp, false);
            baseShape.transform.localScale = new Vector3(.189f, .071f, .09f);
            baseShape.GetComponent<Renderer>().sharedMaterial = hull;
            shade = ShadowPreview.Surface(lamp, "Carved lotus petals", petal, paper).GetComponent<MeshRenderer>();
            var ember = GameObject.CreatePrimitive(PrimitiveType.Sphere);
            ember.name = "Core";
            ember.transform.SetParent(lamp, false);
            ember.transform.localPosition = new Vector3(0f, .037f, -.023f);
            ember.transform.localScale = Vector3.one * .067f;
            ember.GetComponent<MeshRenderer>().sharedMaterial = paper;
            return lamp;
        }

        private static Mesh Petals()
        {
            const int petals = 7;
            var positions = new Vector3[petals * 4];
            var uv = new Vector2[positions.Length];
            var indices = new int[petals * 6];
            for (int i = 0; i < petals; ++i)
            {
                float angle = 2f * Mathf.PI * i / petals;
                var outward = new Vector3(Mathf.Cos(angle), 0f, Mathf.Sin(angle));
                var tangent = new Vector3(outward.z, 0f, -outward.x);
                int p = 4 * i;
                positions[p] = outward * .04f;
                positions[p + 1] = outward * .070f + tangent * .029f + Vector3.up * .045f;
                positions[p + 2] = outward * .099f + Vector3.up * .101f;
                positions[p + 3] = outward * .070f - tangent * .029f + Vector3.up * .045f;
                uv[p] = new Vector2(.5f, 0f);
                uv[p + 1] = new Vector2(0f, .5f);
                uv[p + 2] = new Vector2(.5f, 1f);
                uv[p + 3] = new Vector2(1f, .5f);
                int t = 6 * i;
                indices[t] = indices[t + 3] = p;
                indices[t + 1] = p + 1;
                indices[t + 2] = indices[t + 4] = p + 2;
                indices[t + 5] = p + 3;
            }
            var mesh = new Mesh { name = "Folded lotus", vertices = positions, uv = uv, triangles = indices };
            mesh.RecalculateNormals();
            return mesh;
        }

        private static Mesh Bank(float side)
        {
            const int rows = 10;
            var positions = new Vector3[2 * rows];
            var uv = new Vector2[positions.Length];
            var indices = new int[(rows - 1) * 6];
            for (int row = 0; row < rows; ++row)
            {
                float t = row / (float)(rows - 1);
                float inner = side * (1.39f + .18f * Mathf.Sin(t * 7f + side) + .105f * Mathf.Sin(t * 25f));
                float y = -.99f + 2.04f * t;
                int v = 2 * row;
                positions[v] = new Vector3(inner, y, .14f - .17f * Mathf.Sin(t * 9f));
                positions[v + 1] = new Vector3(side * 2.13f, y, -.09f);
                uv[v] = new Vector2(.42f, t);
                uv[v + 1] = new Vector2(.96f, t);
                if (row == rows - 1) continue;
                int j = 6 * row;
                indices[j] = indices[j + 3] = v;
                indices[j + 1] = v + 1;
                indices[j + 2] = indices[j + 4] = v + 2;
                indices[j + 5] = v + 3;
            }
            var mesh = new Mesh { name = side < 0f ? "West bank" : "East bank", vertices = positions, uv = uv, triangles = indices };
            mesh.RecalculateNormals();
            return mesh;
        }
    }
}
