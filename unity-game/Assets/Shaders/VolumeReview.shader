Shader "Shadow Theatre/Reconstruction"
{
    SubShader
    {
        Tags { "RenderType"="Opaque" }
        Cull Back
        Pass
        {
            CGPROGRAM
            #pragma vertex Vertex
            #pragma fragment Fragment
            #include "UnityCG.cginc"

            struct Surface { float4 vertex : POSITION; float3 normal : NORMAL; fixed4 color : COLOR; };
            struct ToFragment { float4 position : SV_POSITION; float3 normal : TEXCOORD0; fixed4 color : COLOR; };

            ToFragment Vertex(Surface input)
            {
                ToFragment output;
                output.position = UnityObjectToClipPos(input.vertex);
                output.normal = UnityObjectToWorldNormal(input.normal);
                output.color = input.color;
                return output;
            }

            fixed4 Fragment(ToFragment input) : SV_Target
            {
                float3 normal = normalize(input.normal);
                float key = saturate(dot(normal, normalize(float3(-.42,.63,-.66))));
                float rim = saturate(dot(normal, normalize(float3(.75,.58,.28))));
                float3 color = GammaToLinearSpace(input.color.rgb);
                return fixed4(color * (.40 + .72 * key) + color * float3(.18,.10,.05) * rim, 1);
            }
            ENDCG
        }
    }
}
