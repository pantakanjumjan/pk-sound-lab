package com.pksoundlab.dsp

import android.media.audiofx.DynamicsProcessing
import android.util.Log
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min

object DspEngine {
    private const val TAG = "PKSoundLabDSP"

    val BANDS_HZ = floatArrayOf(
        25f, 31.5f, 40f, 50f, 63f, 80f, 100f, 125f, 160f, 200f,
        250f, 315f, 400f, 500f, 630f, 800f, 1000f, 1250f, 1600f, 2000f,
        2500f, 3150f, 4000f, 5000f, 6300f, 8000f, 10000f, 12500f, 16000f, 20000f
    )

    private var dp: DynamicsProcessing? = null
    @Volatile var isAttached: Boolean = false
        private set
    @Volatile var lastError: String = ""
        private set
    @Volatile var lastStateJson: String = ""
        private set

    @Synchronized
    fun attachGlobal(): Boolean {
        if (dp != null && isAttached) return true
        release()
        return try {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2,     // Stereo
                true,  // PreEQ enabled (30-Band Graphic EQ)
                30,    // 30 EQ bands
                true,  // MBC enabled (3-Way Active Crossover: SUB / MID / HIGH)
                3,     // 3 crossover bands
                true,  // PostEQ enabled (Sub-sonic HPF / Air LPF shaping)
                4,     // 4 shaping bands
                true   // Output Limiter enabled
            ).build()

            // audioSession = 0 -> Global Output Mix (YouTube Premium, Spotify, all media apps)
            val engine = DynamicsProcessing(0, 0, config)
            engine.enabled = true
            dp = engine
            isAttached = true
            lastError = ""
            if (lastStateJson.isNotEmpty()) {
                applyStateJson(lastStateJson)
            }
            Log.i(TAG, "Attached DynamicsProcessing to Global Mix (session 0)")
            true
        } catch (e: Throwable) {
            lastError = e.message ?: e.javaClass.simpleName
            isAttached = false
            Log.e(TAG, "Failed to attach DynamicsProcessing", e)
            false
        }
    }

    @Synchronized
    fun applyStateJson(jsonStr: String): Boolean {
        lastStateJson = jsonStr
        val engine = dp ?: run {
            if (!attachGlobal()) return false
            dp ?: return false
        }

        return try {
            val obj = JSONObject(jsonStr)
            val dspOn = obj.optBoolean("dspOn", true)
            val masterDb = obj.optDouble("masterDb", 0.0).toFloat().coerceIn(-24f, 12f)
            val superBass = obj.optBoolean("superBass", false)

            engine.enabled = dspOn
            if (!dspOn) return true

            engine.setInputGainAllChannelsTo(masterDb)

            // 1. 30-Band PreEQ (+ Super Bass boost on 40-80Hz)
            val eqArr = obj.optJSONArray("eq")
            val preEq = DynamicsProcessing.Eq(true, true, 30)
            for (i in 0 until 30) {
                var g = if (eqArr != null && i < eqArr.length()) {
                    eqArr.optDouble(i, 0.0).toFloat()
                } else 0f

                if (superBass && i in 1..5) {
                    g += when (i) {
                        1, 5 -> 3.0f
                        2, 4 -> 5.0f
                        3 -> 6.0f
                        else -> 0f
                    }
                }
                val band = preEq.getBand(i)
                band.isEnabled = true
                band.cutoffFrequency = BANDS_HZ[i]
                band.gain = g.coerceIn(-15f, 15f)
            }
            engine.setPreEqAllChannelsTo(preEq)

            // 2. 3-Way Active Crossover via 3-Band MBC (SUB / MID / HIGH)
            val xo = obj.optJSONObject("xover")
            val sub = xo?.optJSONObject("sub")
            val mid = xo?.optJSONObject("mid")
            val high = xo?.optJSONObject("high")

            val subHpf = (sub?.optDouble("hpf", 28.0) ?: 28.0).toFloat().coerceIn(15f, 80f)
            val subLpf = (sub?.optDouble("lpf", 85.0) ?: 85.0).toFloat().coerceIn(50f, 250f)
            val midLpf = (mid?.optDouble("lpf", 3500.0) ?: 3500.0).toFloat().coerceIn(max(subLpf + 80f, 800f), 8000f)
            val highLpf = (high?.optDouble("lpf", 19000.0) ?: 19000.0).toFloat().coerceIn(8000f, 20000f)

            val subSolo = sub?.optBoolean("solo", false) ?: false
            val midSolo = mid?.optBoolean("solo", false) ?: false
            val highSolo = high?.optBoolean("solo", false) ?: false
            val anySolo = subSolo || midSolo || highSolo

            fun wayGain(w: JSONObject?, isSolo: Boolean): Float {
                val muted = w?.optBoolean("mute", false) ?: false
                val audible = !muted && (!anySolo || isSolo)
                if (!audible) return -60f
                return (w?.optDouble("gain", 0.0) ?: 0.0).toFloat().coerceIn(-15f, 15f)
            }

            val mbc = DynamicsProcessing.Mbc(true, true, 3)
            val cutoffs = floatArrayOf(subLpf, midLpf, 20000f)
            val gains = floatArrayOf(
                wayGain(sub, subSolo),
                wayGain(mid, midSolo),
                wayGain(high, highSolo)
            )

            for (i in 0 until 3) {
                val b = mbc.getBand(i)
                b.isEnabled = true
                b.cutoffFrequency = cutoffs[i]
                b.preGain = gains[i]
                b.postGain = 0f
                b.threshold = -2f
                b.ratio = 1.15f
                b.attackTime = 4f
                b.releaseTime = 80f
                b.kneeWidth = 6f
                b.noiseGateThreshold = -90f
                b.expanderRatio = 1f
            }
            engine.setMbcAllChannelsTo(mbc)

            // 3. PostEQ: Sub-sonic HPF & Ultra-High LPF protection
            val postEq = DynamicsProcessing.Eq(true, true, 4)
            val b0 = postEq.getBand(0)
            b0.isEnabled = true
            b0.cutoffFrequency = max(18f, subHpf - 4f)
            b0.gain = if (subHpf > 25f) -12f else -4f

            val b1 = postEq.getBand(1)
            b1.isEnabled = true
            b1.cutoffFrequency = subLpf
            b1.gain = 0f

            val b2 = postEq.getBand(2)
            b2.isEnabled = true
            b2.cutoffFrequency = min(19500f, highLpf)
            b2.gain = 0f

            val b3 = postEq.getBand(3)
            b3.isEnabled = true
            b3.cutoffFrequency = 20000f
            b3.gain = if (highLpf < 16000f) -10f else 0f
            engine.setPostEqAllChannelsTo(postEq)

            // 4. Anti-clipping Output Limiter
            val limiter = DynamicsProcessing.Limiter(
                true, true, 0,
                2.0f,   // attack ms
                60.0f,  // release ms
                10.0f,  // ratio
                -1.0f,  // threshold dB
                0.0f    // postGain dB
            )
            engine.setLimiterAllChannelsTo(limiter)

            lastError = ""
            true
        } catch (e: Throwable) {
            lastError = e.message ?: e.javaClass.simpleName
            Log.e(TAG, "applyStateJson error", e)
            false
        }
    }

    @Synchronized
    fun release() {
        try {
            dp?.enabled = false
            dp?.release()
        } catch (_: Throwable) {}
        dp = null
        isAttached = false
    }
}
