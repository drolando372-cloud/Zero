package com.example.ui.gl

import android.opengl.GLES20
import android.util.Log

/**
 * Programas GLSL ES 2.0 para renderizado espacial 3D real:
 * - Planetas texturizados con iluminación solar 3D, especular oceánico y luces nocturnas.
 * - Capa 3D independiente de nubes.
 * - Atmósfera Fresnel aditiva.
 * - Anillos planetarios con bandas Cassini/Encke y sombra cónica 3D real.
 * - Estrella turbulenta + corona solar + sombreado de asteroides, estaciones, lunas y naves.
 */
class SpaceGlShaders {

    class Program(vertexSrc: String, fragmentSrc: String) {
        val id: Int = linkProgram(vertexSrc, fragmentSrc)
        val aPos = GLES20.glGetAttribLocation(id, "aPos")
        val aNormal = GLES20.glGetAttribLocation(id, "aNormal")
        val aUv = GLES20.glGetAttribLocation(id, "aUv")

        fun use() = GLES20.glUseProgram(id)
        fun loc(name: String) = GLES20.glGetUniformLocation(id, name)

        fun release() {
            if (id != 0) GLES20.glDeleteProgram(id)
        }
    }

    val planetProgram = Program(PLANET_VS, PLANET_FS)
    val cloudProgram = Program(PLANET_VS, CLOUD_FS)
    val atmosphereProgram = Program(ATMOS_VS, ATMOS_FS)
    val ringProgram = Program(RING_VS, RING_FS)
    val starProgram = Program(PLANET_VS, STAR_FS)
    val litSolidProgram = Program(PLANET_VS, LIT_SOLID_FS)
    val unlitLineProgram = Program(UNLIT_VS, UNLIT_FS)
    val starfieldProgram = Program(STARFIELD_VS, STARFIELD_FS)

    fun releaseAll() {
        planetProgram.release()
        cloudProgram.release()
        atmosphereProgram.release()
        ringProgram.release()
        starProgram.release()
        litSolidProgram.release()
        unlitLineProgram.release()
        starfieldProgram.release()
    }

    companion object {
        private const val TAG = "SpaceGlShaders"

        private fun compileShader(type: Int, src: String): Int {
            val s = GLES20.glCreateShader(type)
            GLES20.glShaderSource(s, src)
            GLES20.glCompileShader(s)
            val status = IntArray(1)
            GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) {
                Log.e(TAG, "Shader error: ${GLES20.glGetShaderInfoLog(s)}")
                GLES20.glDeleteShader(s)
                return 0
            }
            return s
        }

        private fun linkProgram(vsSrc: String, fsSrc: String): Int {
            val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSrc)
            val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSrc)
            val prog = GLES20.glCreateProgram()
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
            val status = IntArray(1)
            GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) {
                Log.e(TAG, "Program link error: ${GLES20.glGetProgramInfoLog(prog)}")
                GLES20.glDeleteProgram(prog)
                return 0
            }
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
            return prog
        }

        private const val PLANET_VS = """
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vWorldNormal = normalize(mat3(uModel) * aNormal);
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val PLANET_FS = """
            precision mediump float;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            uniform sampler2D uAlbedoTex;
            uniform sampler2D uNightTex;
            uniform vec3 uStarPos;
            uniform vec3 uCamPos;
            uniform vec3 uStarColor;
            uniform vec3 uAtmColor;
            uniform float uAtmPresence;
            uniform float uSunIntensity;
            uniform float uFrozen;
            uniform float uUnknownFog;

            void main() {
                vec3 N = normalize(vWorldNormal);
                vec3 V = normalize(uCamPos - vWorldPos);
                vec3 L = normalize(uStarPos - vWorldPos);
                // Mezcla ligera hacia luz frontal de cámara para legibilidad en todo ángulo 3D
                vec3 Lhero = normalize(mix(L, normalize(uCamPos - vWorldPos + vec3(-0.7, 0.3, 0.6)), 0.36));

                if (uUnknownFog > 0.5) {
                    float rim = pow(1.0 - max(dot(N, V), 0.0), 2.5);
                    float grid = step(0.92, abs(sin(vUv.y * 42.0))) * 0.16;
                    vec3 fogCol = vec3(0.05, 0.09, 0.16) + vec3(0.18, 0.34, 0.55) * (rim * 0.65 + grid);
                    gl_FragColor = vec4(fogCol, 1.0);
                    return;
                }

                vec4 albSample = texture2D(uAlbedoTex, vUv);
                vec4 nightSample = texture2D(uNightTex, vUv);
                vec3 albedo = albSample.rgb;
                float oceanMask = albSample.a;

                float ndotl = dot(N, Lhero);
                float dayFactor = smoothstep(-0.16, 0.34, ndotl);
                float ambient = 0.075;
                vec3 diffuse = albedo * (ambient + dayFactor * 1.02 * uSunIntensity) * uStarColor;

                // Brillo de dispersión atmosférica en el terminador
                float terminator = (1.0 - min(1.0, abs(ndotl) * 4.0)) * uAtmPresence * 0.28;
                diffuse += uAtmColor * terminator;

                // Especular oceánico en agua líquida
                if (oceanMask > 0.4 && uFrozen < 0.7) {
                    vec3 H = normalize(Lhero + V);
                    float spec = pow(max(dot(N, H), 0.0), 38.0) * (1.0 - uFrozen) * uSunIntensity * 0.34 * dayFactor;
                    diffuse += uStarColor * spec;
                }

                // Luces nocturnas (ciudades, bioluminiscencia, lava)
                float nightMask = smoothstep(0.20, -0.30, ndotl);
                vec3 litNight = nightSample.rgb * mix(0.25, 1.15, nightMask);
                vec3 col = max(diffuse, litNight);

                // Rim atmosférico sutil sobre la superficie
                float fresnel = pow(1.0 - max(dot(N, V), 0.0), 2.9) * uAtmPresence * (0.35 + dayFactor * 0.75);
                col += uAtmColor * fresnel * 0.88;

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """

        private const val CLOUD_FS = """
            precision mediump float;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            uniform sampler2D uNightTex; // Canal Alpha = cloudAlpha
            uniform vec3 uStarPos;
            uniform vec3 uCamPos;
            uniform vec3 uStarColor;
            uniform vec3 uCloudTint;
            uniform float uSunIntensity;
            uniform float uCloudSpin;

            void main() {
                vec2 uv = vec2(fract(vUv.x + uCloudSpin), vUv.y);
                float alpha = texture2D(uNightTex, uv).a;
                if (alpha < 0.025) discard;
                vec3 N = normalize(vWorldNormal);
                vec3 L = normalize(mix(normalize(uStarPos - vWorldPos), normalize(uCamPos - vWorldPos + vec3(-0.7, 0.3, 0.6)), 0.36));
                float light = 0.14 + smoothstep(-0.18, 0.38, dot(N, L)) * 0.96 * uSunIntensity;
                vec3 col = uCloudTint * uStarColor * light;
                gl_FragColor = vec4(col, clamp(alpha * 0.92, 0.0, 0.94));
            }
        """

        private const val ATMOS_VS = """
            attribute vec3 aPos;
            attribute vec3 aNormal;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vWorldNormal = normalize(mat3(uModel) * aNormal);
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val ATMOS_FS = """
            precision mediump float;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            uniform vec3 uCamPos;
            uniform vec3 uAtmColor;
            uniform float uAlphaScale;
            void main() {
                vec3 N = normalize(vWorldNormal);
                vec3 V = normalize(uCamPos - vWorldPos);
                float rim = pow(clamp(1.0 - abs(dot(N, V)), 0.0, 1.0), 3.0);
                float alpha = rim * uAlphaScale;
                if (alpha < 0.01) discard;
                gl_FragColor = vec4(uAtmColor, clamp(alpha, 0.0, 0.72));
            }
        """

        private const val RING_VS = """
            attribute vec3 aPos;
            attribute vec2 aUv;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            varying vec3 vLocalPos;
            varying vec3 vWorldPos;
            void main() {
                vLocalPos = aPos;
                vWorldPos = (uModel * vec4(aPos, 1.0)).xyz;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val RING_FS = """
            precision mediump float;
            varying vec3 vLocalPos;
            varying vec3 vWorldPos;
            uniform vec3 uPlanetCenter;
            uniform vec3 uStarPos;
            uniform vec3 uRingColorA;
            uniform vec3 uRingColorB;
            uniform vec3 uStarColor;
            uniform float uPlanetRadius;
            uniform float uSeed;

            void main() {
                float r = length(vLocalPos.xz);
                if (r < 1.20 || r > 2.24) discard;
                float innerFade = smoothstep(1.20, 1.32, r);
                float outerFade = smoothstep(2.24, 2.13, r);
                float band1 = 0.5 + 0.5 * sin(r * 46.0 + uSeed);
                float band2 = 0.5 + 0.5 * sin(r * 98.0 + uSeed * 2.1);
                float cassini = smoothstep(0.01, 0.068, abs(r - 1.74));
                float encke = smoothstep(0.005, 0.025, abs(r - 2.04));
                float density = innerFade * outerFade * (0.34 + band1 * 0.36 + band2 * 0.25) * mix(0.08, 1.0, cassini) * mix(0.18, 1.0, encke);
                if (density < 0.02) discard;

                // Sombra cónica real del planeta sobre su propio anillo
                vec3 awayFromStar = normalize(uPlanetCenter - uStarPos);
                vec3 rel = vWorldPos - uPlanetCenter;
                float proj = dot(rel, awayFromStar);
                float shadow = 1.0;
                if (proj > 0.0) {
                    vec3 perp = rel - awayFromStar * proj;
                    float pDist = length(perp) / max(uPlanetRadius, 0.01);
                    shadow = mix(0.14, 1.0, smoothstep(0.86, 1.08, pDist));
                }

                vec3 tone = mix(uRingColorB, uRingColorA, band1 * 0.65 + band2 * 0.35) * uStarColor * (0.78 * shadow);
                gl_FragColor = vec4(tone, clamp(density * 0.85, 0.0, 0.85));
            }
        """

        private const val STAR_FS = """
            precision mediump float;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vUv;
            uniform vec3 uCamPos;
            uniform vec3 uStarColor;
            uniform vec3 uCoreColor;
            uniform float uTime;
            void main() {
                vec3 N = normalize(vWorldNormal);
                vec3 V = normalize(uCamPos - vWorldPos);
                float fresnel = clamp(dot(N, V), 0.0, 1.0);
                float turb = 0.5 + 0.5 * sin(vUv.x * 24.0 + uTime * 1.4) * cos(vUv.y * 16.0 - uTime * 1.1);
                vec3 col = mix(uStarColor, uCoreColor, 0.45 + 0.45 * fresnel + 0.14 * turb);
                gl_FragColor = vec4(col, 1.0);
            }
        """

        private const val LIT_SOLID_FS = """
            precision mediump float;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            uniform vec3 uStarPos;
            uniform vec3 uCamPos;
            uniform vec3 uBaseColor;
            uniform vec3 uEmissiveColor;
            uniform float uMetallic;
            void main() {
                vec3 N = normalize(vWorldNormal);
                vec3 L = normalize(mix(normalize(uStarPos - vWorldPos), normalize(uCamPos - vWorldPos + vec3(-0.6, 0.4, 0.6)), 0.40));
                vec3 V = normalize(uCamPos - vWorldPos);
                float ndotl = max(dot(N, L), 0.0);
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), mix(14.0, 44.0, uMetallic)) * (0.25 + 0.45 * uMetallic);
                float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * 0.22;
                vec3 col = uBaseColor * (0.18 + ndotl * 0.92) + vec3(spec) + uEmissiveColor * (0.85 + rim);
                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """

        private const val UNLIT_VS = """
            attribute vec3 aPos;
            uniform mat4 uMvp;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
                gl_PointSize = 1.0;
            }
        """

        private const val UNLIT_FS = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """

        private const val STARFIELD_VS = """
            attribute vec3 aPos;
            uniform mat4 uMvp;
            uniform float uPointSize;
            varying float vTwinkle;
            void main() {
                gl_Position = uMvp * vec4(aPos, 1.0);
                float h = fract(sin(dot(aPos.xy + aPos.z, vec2(12.9898, 78.233))) * 43758.5453);
                vTwinkle = 0.52 + 0.48 * h;
                gl_PointSize = clamp(uPointSize * (0.72 + 0.58 * h), 1.0, 4.0);
            }
        """

        private const val STARFIELD_FS = """
            precision mediump float;
            uniform vec4 uColor;
            varying float vTwinkle;
            void main() {
                vec2 c = gl_PointCoord - vec2(0.5, 0.5);
                float d = length(c);
                if (d > 0.5) discard;
                float glow = smoothstep(0.5, 0.08, d);
                gl_FragColor = vec4(uColor.rgb, uColor.a * glow * vTwinkle);
            }
        """
    }
}
