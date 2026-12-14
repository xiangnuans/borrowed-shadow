Shader "Shadow Theatre/Stage Surface"
{
    Properties
    {
        _MainTex ("Surface colour", 2D) = "white" {}
        _Color ("Tint", Color) = (1,1,1,1)
        _Cutoff ("Cutout", Range(0,1)) = 0
        _Pigment ("Shadow strength", Range(0,1)) = 0
        _Vignette ("Light falloff", Range(0,1)) = 0
        _Crimson ("Red lacquer", Range(0,1)) = 0
        _Water ("Flow amount", Range(0,1)) = 0
    }
    SubShader
    {
        Tags { "Queue"="AlphaTest" "RenderType"="TransparentCutout" }
        Cull Off
        Pass
        {
            CGPROGRAM
            #pragma vertex Vertex
            #pragma fragment Fragment
            #include "UnityCG.cginc"

            sampler2D _MainTex;
            float4 _MainTex_ST;
            float4 _Color;
            float _Cutoff, _Pigment, _Vignette, _Crimson, _Water;

            struct ToFragment
            {
                float4 position : SV_POSITION;
                float2 uv : TEXCOORD0;
                float2 surface : TEXCOORD1;
            };

            ToFragment Vertex(appdata_base input)
            {
                ToFragment output;
                output.position = UnityObjectToClipPos(input.vertex);
                output.uv = TRANSFORM_TEX(input.texcoord, _MainTex);
                output.surface = input.texcoord;
                return output;
            }

            fixed4 Fragment(ToFragment input) : SV_Target
            {
                float2 uv = input.uv + _Water * float2(sin(input.uv.y * 17 + _Time.y * 1.8) * .006, _Time.y * .028);
                fixed4 texel = tex2D(_MainTex, uv);
                clip(texel.a - _Cutoff);
                float3 lacquer = float3(texel.r * 1.20 + texel.g * .19, texel.g * .57, texel.b * .45);
                texel.rgb = lerp(texel.rgb, lacquer, _Crimson);
                float2 offset = (input.surface - float2(.30,.56)) * float2(.94, .82);
                float shade = 1 - smoothstep(.12, .77, length(offset)) * _Vignette;
                float3 color = lerp(texel.rgb, 1, _Pigment) * _Color.rgb * shade;
                return fixed4(color, 1);
            }
            ENDCG
        }
    }
}
