package me.bmax.apatch.ui.component.bottombar

import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope

private const val LENS_AGSL = """
uniform shader bg;
uniform float2 center;
uniform float2 halfSize;
uniform float radius;
uniform float zoom;
uniform float rim;
uniform float strength;
uniform float disp;
uniform float dim;

float sdBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

half4 main(float2 fc) {
    float2 p = fc - center;
    float d = sdBox(p, halfSize, radius);
    float a = clamp(0.5 - d, 0.0, 1.0);
    if (a <= 0.0) { return half4(0.0); }
    float2 g = float2(
        sdBox(p + float2(1.0, 0.0), halfSize, radius) - sdBox(p - float2(1.0, 0.0), halfSize, radius),
        sdBox(p + float2(0.0, 1.0), halfSize, radius) - sdBox(p - float2(0.0, 1.0), halfSize, radius));
    float2 n = g / max(length(g), 0.0001);
    float depth = clamp(-d / rim, 0.0, 1.0);
    float bend = pow(1.0 - depth, 2.2);
    float2 sp = center + p / zoom + n * bend * strength;
    float2 dv = n * bend * disp;
    float cr = float(bg.eval(sp + dv).r);
    float cg = float(bg.eval(sp).g);
    float cb = float(bg.eval(sp - dv).b);
    float3 col = float3(cr, cg, cb) * dim;
    col = col * 1.35 + 0.05;
    col = mix(col, float3(0.85, 0.9, 1.0), 0.08);
    float2 L = normalize(float2(-0.55, -0.83));
    float rimLight = 1.0 - smoothstep(0.0, 3.5, -d);
    float spec = pow(max(dot(n, L), 0.0), 2.5) * rimLight;
    float back = pow(max(dot(n, -L), 0.0), 2.5) * rimLight * 0.45;
    col += float3(spec + back);
    col *= 1.0 - 0.30 * bend * (1.0 - rimLight);
    float outA = a * 0.96;
    return half4(half3(col * outA), half(outA));
}
"""

/**
 * Draws a glass "lens" that magnifies and refracts the wallpaper behind it:
 * stronger bending and a small colour split near the rim, plus a specular edge.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
class LiquidLensRenderer {
    private val shader = RuntimeShader(LENS_AGSL)
    private val matrix = Matrix()
    private var cachedBitmap: android.graphics.Bitmap? = null
    private var bitmapShader: BitmapShader? = null

    fun draw(
        scope: DrawScope,
        bitmap: ImageBitmap,
        rootSize: Size,
        boxPos: Offset,
        center: Offset,
        half: Size,
        radius: Float,
        zoom: Float,
        dim: Float,
        density: Float,
    ) {
        val src = bitmap.asAndroidBitmap()
        if (cachedBitmap !== src) {
            cachedBitmap = src
            bitmapShader = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val bs = bitmapShader ?: return
        val s = maxOf(rootSize.width / src.width, rootSize.height / src.height)
        val ox = (rootSize.width - src.width * s) / 2f
        val oy = (rootSize.height - src.height * s) / 2f
        matrix.reset()
        matrix.setScale(s, s)
        matrix.postTranslate(ox - boxPos.x, oy - boxPos.y)
        bs.setLocalMatrix(matrix)
        shader.setInputShader("bg", bs)
        shader.setFloatUniform("center", center.x, center.y)
        shader.setFloatUniform("halfSize", half.width, half.height)
        shader.setFloatUniform("radius", radius)
        shader.setFloatUniform("zoom", zoom)
        val rim = half.height * 0.75f
        shader.setFloatUniform("rim", rim)
        shader.setFloatUniform("strength", rim * 0.85f)
        shader.setFloatUniform("disp", 2.2f * density)
        shader.setFloatUniform("dim", dim)
        val margin = 3f
        scope.drawRect(
            brush = ShaderBrush(shader),
            topLeft = Offset(center.x - half.width - margin, center.y - half.height - margin),
            size = Size(half.width * 2f + margin * 2f, half.height * 2f + margin * 2f),
        )
    }
}
