package com.akhilpal.zyvor.backend.player

import android.content.Context
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import android.os.BatteryManager
import android.os.PowerManager
import android.util.Log
import android.view.TextureView
import android.view.View

/**
 * ZYVOR's own real-time video enhancement pipeline, written for ZYVOR against the documented
 * Android graphics APIs (AGSL [RuntimeShader] + [RenderEffect], API 33+). Nothing here is copied
 * from another application: the two stages are standard, published image-processing operations.
 *
 * Stage 1 — contrast-adaptive sharpening (an RCAS-style unsharp pass): a 3x3 neighbourhood is
 * clamped to the local min/max so edges gain detail without ringing or halo overshoot.
 *
 * Stage 2 — filmic tone mapping: shadow lift, a smoothstep S-curve for deeper blacks and luminous
 * highlights, and an ACES-style highlight roll-off so bright areas compress instead of clipping.
 *
 * Both stages run on the GPU as a [RenderEffect.createChainEffect] over the video's TextureView,
 * so they can be switched on and off during playback without rebuilding the ExoPlayer instance.
 * This is a sharpening + tone-mapping chain, not an upscaler: no resolution is invented.
 */
internal enum class EnhancePreset(
    val key: String,
    val label: String,
    val summary: String,
    val sharpness: Float,
    val grainGuard: Float,
    val shadowLift: Float,
    val contrast: Float,
    val rollOff: Float,
) {
    OFF("off", "Off", "No processing", 0f, 0f, 0f, 0f, 0f),
    BALANCED(
        "balanced",
        "Balanced",
        "Gentle detail and tone shaping for everyday viewing",
        0.32f,
        0.55f,
        0.05f,
        0.16f,
        0.55f,
    ),
    CINEMATIC(
        "cinematic",
        "Cinematic",
        "Stronger edge detail, lifted shadows and rolled-off highlights",
        0.58f,
        0.65f,
        0.10f,
        0.26f,
        0.75f,
    ),
    STRONG(
        "strong",
        "Strong",
        "Maximum detail recovery from soft sources; uses the most GPU time",
        0.88f,
        0.75f,
        0.14f,
        0.34f,
        0.90f,
    );

    companion object {
        fun fromKey(key: String?): EnhancePreset =
            entries.firstOrNull { it.key == key } ?: OFF
    }
}

/** Result of the battery/thermal policy that guards the GPU pipeline. */
internal data class EnhanceAvailability(
    val supported: Boolean,
    val allowedNow: Boolean,
    val reason: String,
) {
    /** True only when the effect can actually be drawn this frame. */
    val active: Boolean get() = supported && allowedNow
}

internal object VideoEnhance {
    private const val TAG = "ZyvorEnhance"

    /** AGSL runtime shaders need Android 13 (API 33). */
    val supported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /**
     * Battery-aware gate: enhancement is paused in system battery saver, under 15% while
     * discharging, and when the device reports a severe thermal state, so it never competes with
     * the decoder when the phone is already throttling.
     */
    fun availability(
        context: Context,
        enabled: Boolean,
        preset: EnhancePreset,
    ): EnhanceAvailability {
        if (preset == EnhancePreset.OFF || !enabled) {
            return EnhanceAvailability(supported, false, "")
        }
        if (!supported) {
            return EnhanceAvailability(false, false, "Needs Android 13 or newer")
        }
        val power = context.getSystemService(PowerManager::class.java)
        if (power?.isPowerSaveMode == true) {
            return EnhanceAvailability(true, false, "Paused while Battery Saver is on")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            power != null &&
            power.currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE
        ) {
            return EnhanceAvailability(true, false, "Paused while the device is too warm")
        }
        val battery = context.getSystemService(BatteryManager::class.java)
        val percent = battery?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val charging = battery?.isCharging == true
        if (!charging && percent in 0..14) {
            return EnhanceAvailability(true, false, "Paused at $percent% battery")
        }
        return EnhanceAvailability(true, true, "")
    }

    /**
     * Applies (or clears) the two-pass chain on the video surface. Safe to call repeatedly; any
     * failure is logged and leaves playback untouched.
     */
    fun applyTo(view: TextureView?, preset: EnhancePreset, active: Boolean) {
        if (view == null) return
        if (!active || preset == EnhancePreset.OFF) {
            view.setRenderEffect(null)
            return
        }
        if (view.width <= 0 || view.height <= 0) {
            view.setRenderEffect(null)
            return
        }
        runCatching {
            val sharpen = RuntimeShader(SHARPEN_AGSL).apply {
                setFloatUniform("resolution", view.width.toFloat(), view.height.toFloat())
                setFloatUniform("sharpness", preset.sharpness)
                setFloatUniform("grainGuard", preset.grainGuard)
            }
            val filmic = RuntimeShader(FILMIC_AGSL).apply {
                setFloatUniform("shadowLift", preset.shadowLift)
                setFloatUniform("contrast", preset.contrast)
                setFloatUniform("rollOff", preset.rollOff)
            }
            val sharpened = RenderEffect.createRuntimeShaderEffect(sharpen, "content")
            val toned = RenderEffect.createRuntimeShaderEffect(filmic, "content")
            view.setRenderEffect(RenderEffect.createChainEffect(toned, sharpened))
        }.onFailure {
            Log.w(TAG, "Enhancement chain unavailable, playing without it", it)
            runCatching { view.setRenderEffect(null) }
        }
    }
}

/**
 * Holds the effect state for one video surface so recomposition does not rebuild shaders and the
 * effect is re-applied when the view is re-laid out or the preset changes.
 */
internal class VideoEnhanceController {
    private var target: TextureView? = null
    private var preset = EnhancePreset.OFF
    private var active = false
    private var appliedKey = ""

    private val layoutListener =
        View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> render(force = true) }

    fun update(view: TextureView?, nextPreset: EnhancePreset, nextActive: Boolean) {
        if (view !== target) {
            target?.removeOnLayoutChangeListener(layoutListener)
            runCatching { target?.setRenderEffect(null) }
            target = view
            view?.addOnLayoutChangeListener(layoutListener)
            appliedKey = ""
        }
        preset = nextPreset
        active = nextActive
        render(force = false)
    }

    fun release() {
        target?.removeOnLayoutChangeListener(layoutListener)
        runCatching { target?.setRenderEffect(null) }
        target = null
        appliedKey = ""
    }

    private fun render(force: Boolean) {
        val view = target ?: return
        val key = "${preset.key}|$active|${view.width}x${view.height}"
        if (!force && key == appliedKey) return
        appliedKey = key
        VideoEnhance.applyTo(view, preset, active)
    }
}

/** Stage 1: contrast-adaptive (RCAS-style) sharpening with local-range clamping. */
private const val SHARPEN_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float sharpness;
uniform float grainGuard;

float luma(float3 c) {
    return dot(c, float3(0.2126, 0.7152, 0.0722));
}

half4 main(float2 p) {
    float2 texel = 1.0 / max(resolution, float2(1.0));
    half4 centerSample = content.eval(p);
    float3 c = float3(centerSample.rgb);

    float3 n = float3(content.eval(p - float2(0.0, texel.y)).rgb);
    float3 s = float3(content.eval(p + float2(0.0, texel.y)).rgb);
    float3 w = float3(content.eval(p - float2(texel.x, 0.0)).rgb);
    float3 e = float3(content.eval(p + float2(texel.x, 0.0)).rgb);
    float3 nw = float3(content.eval(p - texel).rgb);
    float3 ne = float3(content.eval(p + float2(texel.x, -texel.y)).rgb);
    float3 sw = float3(content.eval(p + float2(-texel.x, texel.y)).rgb);
    float3 se = float3(content.eval(p + texel).rgb);

    float3 lo = min(min(min(n, s), min(w, e)), min(min(nw, ne), min(sw, se)));
    float3 hi = max(max(max(n, s), max(w, e)), max(max(nw, ne), max(sw, se)));
    lo = min(lo, c);
    hi = max(hi, c);

    float3 cross = (n + s + w + e) * 0.25;
    float3 detail = c - cross;

    // Where the neighbourhood already has strong contrast, hold back so ringing cannot build up.
    float localContrast = clamp(luma(hi - lo), 0.0, 1.0);
    float gain = sharpness * (1.0 - 0.55 * localContrast);
    float3 sharpened = c + detail * gain * 2.0;

    // Clamp overshoot inside a fraction of the local range: crisp edges, no white halos.
    float3 limit = (hi - lo) * grainGuard;
    float3 clamped = clamp(sharpened, lo - limit, hi + limit);
    return half4(half3(clamp(clamped, 0.0, 1.0)), centerSample.a);
}
"""

/** Stage 2: shadow lift, smoothstep S-curve and ACES-style highlight roll-off. */
private const val FILMIC_AGSL = """
uniform shader content;
uniform float shadowLift;
uniform float contrast;
uniform float rollOff;

float3 acesFilm(float3 x) {
    float3 a = x * (2.51 * x + 0.03);
    float3 b = x * (2.43 * x + 0.59) + 0.14;
    return clamp(a / max(b, float3(0.0001)), 0.0, 1.0);
}

half4 main(float2 p) {
    half4 src = content.eval(p);
    float3 c = clamp(float3(src.rgb), 0.0, 1.0);

    // Lift the toe of the curve so shadow detail stays readable without washing out mid-tones.
    float3 lifted = c + shadowLift * (1.0 - c) * (1.0 - c) * 0.5;

    // Smoothstep S-curve: deeper blacks, more separation in the highlights.
    float3 sCurve = lifted * lifted * (3.0 - 2.0 * lifted);
    float3 shaped = mix(lifted, sCurve, contrast);

    // Highlight roll-off: compress the top end instead of clipping it.
    float3 filmic = acesFilm(shaped);
    float3 outColor = mix(shaped, filmic, rollOff);

    return half4(half3(clamp(outColor, 0.0, 1.0)), src.a);
}
"""
