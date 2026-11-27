package com.example.engine.render

import android.opengl.GLES30
import android.util.Log

object ShaderLibrary {

    fun compileProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSrc)
        if (vs == 0 || fs == 0) return 0
        val program = GLES30.glCreateProgram()
        GLES30.glAttachShader(program, vs)
        GLES30.glAttachShader(program, fs)
        GLES30.glLinkProgram(program)
        val status = IntArray(1)
        GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ShaderLibrary", "Link error: ${GLES30.glGetProgramInfoLog(program)}")
            GLES30.glDeleteProgram(program)
            return 0
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ShaderLibrary", "Compile error: ${GLES30.glGetShaderInfoLog(shader)}")
            GLES30.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    const val SHADOW_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
uniform mat4 uLightMvp;
void main() {
    gl_Position = uLightMvp * vec4(aPos, 1.0);
}
"""

    const val SHADOW_FRAGMENT = """#version 300 es
precision mediump float;
out vec4 fragColor;
void main() {
    fragColor = vec4(gl_FragCoord.z, 0.0, 0.0, 1.0);
}
"""

    // Atmospheric Rayleigh/Mie Sky Dome + Dynamic Sun, Moon, Stars, and FBM Volumetric Clouds
    const val SKY_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
uniform mat4 uViewProj;
uniform vec3 uCamPos;
out vec3 vDir;
void main() {
    vDir = aPos;
    vec4 pos = uViewProj * vec4(aPos * 900.0 + uCamPos, 1.0);
    gl_Position = pos.xyww;
}
"""

    const val SKY_FRAGMENT = """#version 300 es
precision highp float;
in vec3 vDir;
out vec4 fragColor;

uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uZenithColor;
uniform vec3 uHorizonColor;
uniform float uNightFactor;
uniform float uCloudDensity;
uniform float uFogDensity;
uniform float uTime;
uniform float uLightning;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p *= 2.04;
        a *= 0.5;
    }
    return v;
}

void main() {
    vec3 d = normalize(vDir);
    float h = clamp(d.y, 0.0, 1.0);
    vec3 sky = mix(uHorizonColor, uZenithColor, pow(h, 0.55));

    // Sun disc + Mie scattering halo
    float sunDot = max(dot(d, normalize(uSunDir)), 0.0);
    float sunHalo = pow(sunDot, 12.0) * 0.45 + pow(sunDot, 180.0) * 1.4;
    float sunDisc = smoothstep(0.9985, 0.9996, sunDot) * 2.5;
    float dayVis = 1.0 - smoothstep(0.55, 0.95, uNightFactor);
    sky += uSunColor * (sunHalo + sunDisc) * dayVis;

    // Moon & Starfield at night
    if (uNightFactor > 0.15) {
        vec3 moonDir = normalize(vec3(-uSunDir.x, max(abs(uSunDir.y), 0.25), -uSunDir.z));
        float moonDot = max(dot(d, moonDir), 0.0);
        float moonDisc = smoothstep(0.9982, 0.9991, moonDot) * 1.35;
        float moonGlow = pow(moonDot, 45.0) * 0.28;
        sky += vec3(0.75, 0.85, 1.0) * (moonDisc + moonGlow) * uNightFactor;

        if (d.y > 0.04) {
            vec2 starUv = d.xz / (d.y + 0.35) * 160.0;
            float s = hash(floor(starUv));
            if (s > 0.993) {
                float twinkle = 0.65 + 0.35 * sin(uTime * 3.0 + s * 100.0);
                sky += vec3(0.85, 0.92, 1.0) * twinkle * uNightFactor * (1.0 - uCloudDensity * 0.85) * smoothstep(0.04, 0.25, d.y);
            }
        }
    }

    // Moving FBM Volumetric-style Clouds
    if (d.y > 0.02 && uCloudDensity > 0.02) {
        vec2 cloudUv = d.xz / (d.y + 0.14) * 1.35 + vec2(uTime * 0.014, uTime * 0.006);
        float n = fbm(cloudUv);
        float threshold = mix(0.78, 0.22, uCloudDensity);
        float cloudMask = smoothstep(threshold, threshold + 0.28, n);
        float cloudLight = fbm(cloudUv + normalize(uSunDir).xz * 0.18);
        vec3 cloudLit = mix(vec3(0.22, 0.26, 0.34), uSunColor * 1.05 + vec3(0.35), dayVis);
        vec3 cloudShadow = mix(vec3(0.06, 0.08, 0.14), vec3(0.38, 0.43, 0.52), dayVis);
        vec3 cloudCol = mix(cloudLit, cloudShadow, smoothstep(0.35, 0.75, cloudLight));
        float horizonFade = smoothstep(0.02, 0.18, d.y);
        sky = mix(sky, cloudCol, cloudMask * horizonFade * (0.65 + 0.35 * uCloudDensity));
    }

    // Horizon fog & lightning
    float fogBand = exp(-max(d.y, 0.0) * mix(10.0, 2.2, uFogDensity));
    sky = mix(sky, uHorizonColor, fogBand * (0.45 + uFogDensity * 0.5));
    sky += vec3(0.75, 0.85, 1.0) * uLightning * 0.7;

    fragColor = vec4(sky, 1.0);
}
"""

    // PBR-Inspired World Shader with GGX Specular, Wetness Reflections, Shadow Map PCF, Emissives & Atmospheric Fog
    const val WORLD_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec3 aColor;
layout(location = 3) in vec3 aMaterial; // x=roughness, y=metallic, z=emissiveIntensity

uniform mat4 uModel;
uniform mat4 uViewProj;
uniform mat4 uLightMvp;

out vec3 vWorldPos;
out vec3 vNormal;
out vec3 vColor;
out vec3 vMaterial;
out vec4 vShadowCoord;

void main() {
    vec4 worldPos = uModel * vec4(aPos, 1.0);
    vWorldPos = worldPos.xyz;
    vNormal = mat3(uModel) * aNormal;
    vColor = aColor;
    vMaterial = aMaterial;
    vShadowCoord = uLightMvp * worldPos;
    gl_Position = uViewProj * worldPos;
}
"""

    const val WORLD_FRAGMENT = """#version 300 es
precision highp float;

in vec3 vWorldPos;
in vec3 vNormal;
in vec3 vColor;
in vec3 vMaterial;
in vec4 vShadowCoord;

out vec4 fragColor;

uniform vec3 uCamPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uSkyAmbient;
uniform vec3 uGroundAmbient;
uniform vec3 uHorizonColor;
uniform float uNightFactor;
uniform float uFogDensity;
uniform float uRainIntensity;
uniform float uDrawDistance;
uniform float uShadowEnabled;
uniform float uLightning;
uniform sampler2D uShadowMap;

float hash3(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float calcShadow(vec4 shadowCoord, vec3 N, vec3 L) {
    if (uShadowEnabled < 0.5) return 1.0;
    vec3 proj = shadowCoord.xyz / shadowCoord.w;
    proj = proj * 0.5 + 0.5;
    if (proj.x < 0.01 || proj.x > 0.99 || proj.y < 0.01 || proj.y > 0.99 || proj.z > 1.0) {
        return 1.0;
    }
    float bias = max(0.0025 * (1.0 - dot(N, L)), 0.0008);
    float shadow = 0.0;
    vec2 texelSize = vec2(1.0 / 1024.0);
    for (int x = -1; x <= 1; x++) {
        for (int y = -1; y <= 1; y++) {
            float pcfDepth = texture(uShadowMap, proj.xy + vec2(x, y) * texelSize).r;
            shadow += (proj.z - bias > pcfDepth) ? 0.25 : 1.0;
        }
    }
    return shadow / 9.0;
}

void main() {
    vec3 N = normalize(vNormal);
    vec3 V = normalize(uCamPos - vWorldPos);
    vec3 L = normalize(uSunDir);

    // Subtle procedural micro-detail so large surfaces look richly textured
    float micro = (hash3(floor(vWorldPos * 2.5)) - 0.5) * 0.07;
    vec3 albedo = clamp(vColor + micro * (1.0 - vMaterial.z), 0.0, 1.0);

    // Rain wetness makes horizontal surfaces & roads glossier (GTA-style wet sheen)
    float wetness = uRainIntensity * smoothstep(0.4, 0.95, N.y);
    float roughness = clamp(mix(vMaterial.x, 0.10, wetness * 0.78), 0.06, 0.98);
    float metallic = vMaterial.y;
    float emissiveFlag = vMaterial.z;

    // Hemisphere Ambient + Procedural AO
    float hemi = N.y * 0.5 + 0.5;
    vec3 ambient = mix(uGroundAmbient, uSkyAmbient, hemi) * albedo;

    // Cook-Torrance inspired GGX Specular + Lambert Diffuse
    float NdotL = max(dot(N, L), 0.0);
    vec3 H = normalize(L + V);
    float NdotH = max(dot(N, H), 0.0);
    float NdotV = max(dot(N, V), 0.001);

    float a = roughness * roughness;
    float a2 = a * a;
    float denom = (NdotH * NdotH * (a2 - 1.0) + 1.0);
    float D = a2 / max(3.14159 * denom * denom, 0.0001);

    vec3 F0 = mix(vec3(0.04), albedo, metallic);
    vec3 F = F0 + (1.0 - F0) * pow(1.0 - max(dot(H, V), 0.0), 5.0);

    float shadow = calcShadow(vShadowCoord, N, L);
    vec3 diffuse = (1.0 - metallic) * albedo / 3.14159;
    vec3 spec = (D * F) * 0.35;
    vec3 direct = (diffuse * 2.2 + spec) * uSunColor * NdotL * shadow;

    // Sky/Water Fresnel reflection for glass buildings & wet roads
    vec3 R = reflect(-V, N);
    float fresnel = pow(1.0 - NdotV, 4.0);
    vec3 envRefl = mix(uHorizonColor, uSkyAmbient * 1.4, clamp(R.y * 0.5 + 0.5, 0.0, 1.0));
    vec3 reflection = envRefl * fresnel * (1.0 - roughness) * (0.35 + metallic * 0.65 + wetness * 0.55);

    // Nighttime building windows, streetlights, vehicle headlights, runway lights
    vec3 emissive = vec3(0.0);
    if (emissiveFlag > 0.01) {
        float nightBoost = mix(0.15, 1.55, uNightFactor);
        // Window grid modulation on vertical faces
        if (emissiveFlag < 1.5 && abs(N.y) < 0.3) {
            float wx = step(0.32, fract(vWorldPos.x * 0.35 + vWorldPos.z * 0.35));
            float wy = step(0.38, fract(vWorldPos.y * 0.32));
            float winSeed = hash3(floor(vec3(vWorldPos.x * 0.35 + vWorldPos.z * 0.35, vWorldPos.y * 0.32, 1.0)));
            float litWin = step(0.42, winSeed) * wx * wy;
            emissive = albedo * litWin * nightBoost * 1.3;
        } else {
            emissive = albedo * emissiveFlag * nightBoost;
        }
    }

    // Subtle warm streetlight bounce on low roads at night
    if (uNightFactor > 0.25 && vWorldPos.y < 1.5 && N.y > 0.7) {
        float streetPool = pow(max(0.0, sin(vWorldPos.x * 0.14) * cos(vWorldPos.z * 0.14)), 6.0);
        emissive += vec3(1.0, 0.76, 0.42) * streetPool * uNightFactor * 0.28 * (1.0 + wetness * 0.8);
    }

    vec3 color = ambient + direct + reflection + emissive;
    color += vec3(0.65, 0.78, 1.0) * uLightning * 0.35 * hemi;

    // Distance & height atmospheric perspective fog
    float dist = length(uCamPos - vWorldPos);
    float distRatio = clamp(dist / max(uDrawDistance, 150.0), 0.0, 1.0);
    float fogFactor = 1.0 - exp(-dist * (0.0009 + uFogDensity * 0.0085));
    float heightFog = exp(-max(vWorldPos.y, 0.0) * 0.04) * uFogDensity * 0.45;
    float totalFog = clamp(max(fogFactor, distRatio * distRatio * 0.85) + heightFog * distRatio, 0.0, 1.0);

    color = mix(color, uHorizonColor, totalFog);
    fragColor = vec4(color, 1.0);
}
"""

    // Animated Fresnel Reflective Water Shader
    const val WATER_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
uniform mat4 uViewProj;
out vec3 vWorldPos;
void main() {
    vWorldPos = aPos;
    gl_Position = uViewProj * vec4(aPos, 1.0);
}
"""

    const val WATER_FRAGMENT = """#version 300 es
precision highp float;
in vec3 vWorldPos;
out vec4 fragColor;

uniform vec3 uCamPos;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uHorizonColor;
uniform vec3 uZenithColor;
uniform float uTime;
uniform float uWindSpeed;
uniform float uFogDensity;
uniform float uDrawDistance;
uniform float uReflectionQuality;

void main() {
    vec2 p = vWorldPos.xz;
    float waveScale = 0.22 + uWindSpeed * 0.03;
    float w1 = sin(p.x * 0.35 + uTime * 1.8) * cos(p.y * 0.28 + uTime * 1.3);
    float w2 = sin(p.x * 0.85 - uTime * 2.4 + p.y * 0.65) * 0.5;
    float dx = cos(p.x * 0.35 + uTime * 1.8) * 0.12 * waveScale + cos(p.x * 0.85 - uTime * 2.4 + p.y * 0.65) * 0.08 * waveScale;
    float dz = sin(p.y * 0.28 + uTime * 1.3) * 0.12 * waveScale + cos(p.y * 0.65 + p.x * 0.85 - uTime * 2.4) * 0.08 * waveScale;

    vec3 N = normalize(vec3(-dx, 1.0, -dz));
    vec3 V = normalize(uCamPos - vWorldPos);
    vec3 L = normalize(uSunDir);

    float fresnel = 0.04 + 0.96 * pow(1.0 - max(dot(N, V), 0.0), 4.5);
    vec3 deepWater = vec3(0.02, 0.10, 0.18) * (0.45 + 0.55 * max(L.y, 0.15));
    vec3 skyRefl = mix(uHorizonColor, uZenithColor, 0.35 + 0.35 * fresnel);

    vec3 H = normalize(L + V);
    float specPow = mix(90.0, 220.0, clamp(uReflectionQuality * 0.5, 0.0, 1.0));
    float spec = pow(max(dot(N, H), 0.0), specPow) * 1.8;

    vec3 col = mix(deepWater, skyRefl, fresnel * (0.5 + 0.25 * uReflectionQuality)) + uSunColor * spec;
    col += vec3(0.04, 0.09, 0.12) * max(w1 + w2, 0.0) * 0.25;

    float dist = length(uCamPos - vWorldPos);
    float fog = clamp(1.0 - exp(-dist * (0.0009 + uFogDensity * 0.0085)), 0.0, 1.0);
    col = mix(col, uHorizonColor, fog);

    fragColor = vec4(col, 0.92);
}
"""

    // Dynamic 3D Rain Particle Shader
    const val RAIN_VERTEX = """#version 300 es
layout(location = 0) in vec3 aSeed; // x, y, z normalized 0..1
uniform mat4 uViewProj;
uniform vec3 uCamPos;
uniform float uTime;
uniform float uWindX;
uniform float uWindZ;
void main() {
    vec3 box = vec3(50.0, 28.0, 50.0);
    vec3 pos;
    pos.x = mod(aSeed.x * box.x + uTime * uWindX * 1.4 - uCamPos.x + 25.0, box.x) + uCamPos.x - 25.0;
    pos.z = mod(aSeed.z * box.z + uTime * uWindZ * 1.4 - uCamPos.z + 25.0, box.z) + uCamPos.z - 25.0;
    pos.y = mod(aSeed.y * box.y - uTime * 24.0 - uCamPos.y + 14.0, box.y) + uCamPos.y - 14.0;
    gl_Position = uViewProj * vec4(pos, 1.0);
}
"""

    const val RAIN_FRAGMENT = """#version 300 es
precision mediump float;
uniform float uRainAlpha;
out vec4 fragColor;
void main() {
    fragColor = vec4(0.75, 0.84, 0.96, uRainAlpha);
}
"""

    // Post-Processing Camera Optics & Signal Shader (Exposure/ISO/EV/WB/Focus/FXAA/Video Interference)
    const val POST_VERTEX = """#version 300 es
layout(location = 0) in vec2 aPos;
layout(location = 1) in vec2 aTex;
out vec2 vTex;
void main() {
    vTex = aTex;
    gl_Position = vec4(aPos, 0.0, 1.0);
}
"""

    const val POST_FRAGMENT = """#version 300 es
precision highp float;
in vec2 vTex;
out vec4 fragColor;

uniform sampler2D uSceneTex;
uniform vec2 uTexelSize;
uniform float uExposureMult;
uniform vec3 uWhiteBalanceMult;
uniform float uFocusBlur;
uniform float uIsoGrain;
uniform float uFxaaEnabled;
uniform float uSignalNoise;
uniform float uTime;

float rand(vec2 co) {
    return fract(sin(dot(co, vec2(12.9898, 78.233))) * 43758.5453);
}

vec3 acesToneMap(vec3 x) {
    float a = 2.51;
    float b = 0.03;
    float c = 2.43;
    float d = 0.59;
    float e = 0.14;
    return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
}

void main() {
    vec2 uv = vTex;

    // Video TX / Camera malfunction horizontal glitch offset
    if (uSignalNoise > 0.05) {
        float band = step(0.84, rand(vec2(floor(uv.y * 42.0), floor(uTime * 18.0))));
        uv.x += (rand(vec2(uv.y, uTime)) - 0.5) * 0.06 * uSignalNoise * band;
    }

    vec3 col = texture(uSceneTex, uv).rgb;

    // FXAA-style edge smoothing
    if (uFxaaEnabled > 0.5 && uFocusBlur < 0.05) {
        vec3 cN = texture(uSceneTex, uv + vec2(0.0, uTexelSize.y)).rgb;
        vec3 cS = texture(uSceneTex, uv - vec2(0.0, uTexelSize.y)).rgb;
        vec3 cE = texture(uSceneTex, uv + vec2(uTexelSize.x, 0.0)).rgb;
        vec3 cW = texture(uSceneTex, uv - vec2(uTexelSize.x, 0.0)).rgb;
        vec3 avg = (cN + cS + cE + cW) * 0.25;
        float contrast = length(col - avg);
        col = mix(col, avg, smoothstep(0.06, 0.28, contrast) * 0.65);
    }

    // Manual focus defocus blur simulation
    if (uFocusBlur > 0.01) {
        float r = uFocusBlur * 3.5;
        vec3 b = col;
        b += texture(uSceneTex, uv + vec2(r, 0.0) * uTexelSize).rgb;
        b += texture(uSceneTex, uv - vec2(r, 0.0) * uTexelSize).rgb;
        b += texture(uSceneTex, uv + vec2(0.0, r) * uTexelSize).rgb;
        b += texture(uSceneTex, uv - vec2(0.0, r) * uTexelSize).rgb;
        col = b * 0.2;
    }

    // White Balance + Exposure + ACES Filmic Tone Mapping
    col *= uWhiteBalanceMult * uExposureMult;
    col = acesToneMap(col);

    // High-ISO sensor grain
    if (uIsoGrain > 0.001) {
        float grain = (rand(uv + fract(uTime)) - 0.5) * uIsoGrain;
        col = clamp(col + grain, 0.0, 1.0);
    }

    // Signal static & scanline degradation on failure
    if (uSignalNoise > 0.02) {
        float staticNoise = (rand(uv * 220.0 + uTime) - 0.5) * uSignalNoise * 0.55;
        float scanline = sin(uv.y * 360.0 + uTime * 30.0) * 0.08 * uSignalNoise;
        col = clamp(col + staticNoise - scanline, 0.0, 1.0);
    }

    fragColor = vec4(col, 1.0);
}
"""

    // Overlay Quad Shader (used ONLY for optional telemetry overlay in video encoder)
    const val OVERLAY_FRAGMENT = """#version 300 es
precision mediump float;
in vec2 vTex;
uniform sampler2D uOverlayTex;
out vec4 fragColor;
void main() {
    fragColor = texture(uOverlayTex, vec2(vTex.x, 1.0 - vTex.y));
}
"""
}
