Shader "Shadow Theatre/Water Marker"
{
    Properties { _Color ("Colour", Color) = (1, .8, .45, .8) }
    SubShader
    {
        Tags { "Queue"="Transparent" "RenderType"="Transparent" }
        Blend SrcAlpha OneMinusSrcAlpha
        ZWrite Off
        Cull Off
        Pass
        {
            CGPROGRAM
            #pragma vertex vert_img
            #pragma fragment Fragment
            #include "UnityCG.cginc"
            float4 _Color;
            fixed4 Fragment(v2f_img input) : SV_Target
            {
                float2 p = input.uv * 2 - 1;
                float d = length(p);
                float contour = exp(-pow((d - .72) * 21, 2));
                float glow = exp(-d*d*3.7);
                return float4(_Color.rgb, _Color.a * saturate(contour*.78 + glow*.32));
            }
            ENDCG
        }
    }
}
