package com.proflane.app.data

import android.content.Context
import com.proflane.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val plan: String,
    val reportsLeft: Int,
) {
    val initials: String
        get() = name.trim().split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "P" }
}

data class ScanStepResult(
    val headline: String,
    val value: String,
    val confidence: Double,
    val detail: String,
)

data class ScanSnapshot(
    val id: String,
    val step: Int,
    val complete: Boolean,
    val vin: String?,
    val plate: String?,
    val shape: ScanStepResult?,
    val vinStep: ScanStepResult?,
    val plateStep: ScanStepResult?,
    val report: Vehicle?,
)

/* ------------------------- AI body inspection ------------------------- */

data class DefectBox(val x: Float, val y: Float, val w: Float, val h: Float)

data class BodyDefect(
    val type: String,
    val severity: String,
    val confidence: Double,
    val note: String,
    val box: DefectBox,
    val paintMark: Boolean,
)

data class PaintFinding(val verdict: String, val confidence: Double, val note: String)

data class LightingReport(
    val score: Int,
    val level: String,
    val issues: List<String>,
    val advice: List<String>,
)

data class BodyInspection(
    val id: String,
    val vin: String,
    val panel: String,
    val score: Int,
    val provider: String,
    val defects: List<BodyDefect>,
    val paintMatch: Int,
    val paintFindings: List<PaintFinding>,
    val lighting: LightingReport,
    val summary: String,
    val retake: Boolean,
)

data class GuideShot(
    val panel: String,
    val hint: String,
    val distance: String,
    val angle: String,
)

data class BodyGuide(
    val shots: List<GuideShot>,
    val lighting: List<String>,
    val avoid: List<String>,
    val paint: List<String>,
)

class ApiException(message: String, val code: Int = 0) : Exception(message)

/** Keeps the bearer token between launches. */
object Session {
    private const val PREFS = "proflane_session"
    private const val KEY = "token"

    private var prefs: android.content.SharedPreferences? = null
    var token: String? = null
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        token = p.getString(KEY, null)
    }

    fun set(token: String?) {
        this.token = token
        prefs?.edit()?.apply {
            if (token == null) remove(KEY) else putString(KEY, token)
        }?.apply()
    }

    val signedIn: Boolean get() = token != null
}

object Api {
    var baseUrl: String = BuildConfig.API_BASE

    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private suspend fun send(request: Request): JSONObject = withContext(Dispatchers.IO) {
        client.newCall(request).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val message = runCatching {
                    JSONObject(text).optString("error")
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Request failed (${response.code})."
                throw ApiException(message, response.code)
            }
            if (text.isBlank()) JSONObject() else JSONObject(text)
        }
    }

    private fun url(path: String) = baseUrl.trimEnd('/') + path

    private fun request(path: String, body: JSONObject? = null, method: String = "GET"): Request {
        val builder = Request.Builder().url(url(path))
        when {
            body != null -> builder.method(method, body.toString().toRequestBody(jsonType))
            method == "GET" -> builder.get()
            else -> builder.method(method, ByteArray(0).toRequestBody(null))
        }
        Session.token?.let { builder.header("authorization", "Bearer $it") }
        return builder.build()
    }

    /* ------------------------------- auth ------------------------------- */

    suspend fun signIn(email: String, password: String): UserDto {
        val body = JSONObject().put("email", email).put("password", password)
        val result = send(request("/api/auth/login", body, "POST"))
        Session.set(result.optString("token"))
        return userFrom(result.getJSONObject("user"))
    }

    suspend fun signUp(name: String, email: String, password: String): UserDto {
        val body = JSONObject().put("name", name).put("email", email).put("password", password)
        val result = send(request("/api/auth/signup", body, "POST"))
        Session.set(result.optString("token"))
        return userFrom(result.getJSONObject("user"))
    }

    suspend fun signInWithProvider(provider: String): UserDto {
        val body = JSONObject().put("provider", provider)
        val result = send(request("/api/auth/oauth", body, "POST"))
        Session.set(result.optString("token"))
        return userFrom(result.getJSONObject("user"))
    }

    suspend fun signOut() {
        runCatching { send(request("/api/auth/signout", JSONObject(), "POST")) }
        Session.set(null)
    }

    suspend fun me(): UserDto {
        val result = send(request("/api/me"))
        return userFrom(result.getJSONObject("user"))
    }

    private fun userFrom(json: JSONObject) = UserDto(
        id = json.text("id"),
        name = json.text("name"),
        email = json.text("email"),
        plan = json.text("plan"),
        reportsLeft = json.optInt("reports_left"),
    )

    /* --------------------------- verification --------------------------- */

    suspend fun verify(query: String): Vehicle {
        val body = JSONObject().put("query", query)
        val result = send(request("/api/vin/verify", body, "POST"))
        return vehicleFromReport(result.getJSONObject("report"))
    }

    suspend fun report(vin: String): Vehicle {
        val result = send(request("/api/vehicles/$vin"))
        return vehicleFromReport(result.getJSONObject("report"))
    }

    /* ----------------------------- listings ----------------------------- */

    suspend fun marketplace(): List<Vehicle> {
        val result = send(request("/api/marketplace"))
        return vehicles(result.optJSONArray("vehicles"))
    }

    suspend fun saved(): List<Vehicle> {
        val result = send(request("/api/saved"))
        return vehicles(result.optJSONArray("vehicles"))
    }

    suspend fun save(vin: String): List<Vehicle> {
        val result = send(request("/api/saved", JSONObject().put("vin", vin), "POST"))
        return vehicles(result.optJSONArray("vehicles"))
    }

    suspend fun unsave(vin: String): List<Vehicle> {
        val result = send(request("/api/saved/$vin", null, "DELETE"))
        return vehicles(result.optJSONArray("vehicles"))
    }

    private fun vehicles(array: JSONArray?): List<Vehicle> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let { vehicleFromListing(it) }
        }
    }

    /* ------------------------------ scans ------------------------------- */

    suspend fun startScan(): ScanSnapshot {
        val result = send(request("/api/scans", JSONObject(), "POST"))
        return scanFrom(result.getJSONObject("scan"))
    }

    suspend fun scanStep(
        scanId: String,
        step: String,
        image: ByteArray,
    ): ScanSnapshot {
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("step", step)
            .addFormDataPart(
                "image",
                "$step.jpg",
                image.toRequestBody("image/jpeg".toMediaType()),
            )
            .build()
        val builder = Request.Builder().url(url("/api/scans/$scanId/steps")).post(multipart)
        Session.token?.let { builder.header("authorization", "Bearer $it") }
        val result = send(builder.build())
        return scanFrom(result.getJSONObject("scan"))
    }

    /* --------------------------- body inspection -------------------------- */

    suspend fun inspectGuide(): BodyGuide {
        val result = send(request("/api/inspect/guide"))
        val guide = result.getJSONObject("guide")
        val shots = guide.optJSONArray("shots") ?: JSONArray()
        return BodyGuide(
            shots = (0 until shots.length()).mapNotNull { index ->
                shots.optJSONObject(index)?.let {
                    GuideShot(
                        panel = it.text("panel"),
                        hint = it.text("hint"),
                        distance = it.text("distance"),
                        angle = it.text("angle"),
                    )
                }
            },
            lighting = strings(guide.optJSONArray("lighting")),
            avoid = strings(guide.optJSONArray("avoid")),
            paint = strings(guide.optJSONArray("paint")),
        )
    }

    suspend fun inspectBody(vin: String, panel: String, image: ByteArray): BodyInspection {
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("vin", vin)
            .addFormDataPart("panel", panel)
            .addFormDataPart(
                "image",
                "${panel.lowercase()}.jpg",
                image.toRequestBody("image/jpeg".toMediaType()),
            )
            .build()
        val builder = Request.Builder().url(url("/api/inspect")).post(multipart)
        Session.token?.let { builder.header("authorization", "Bearer $it") }
        val result = send(builder.build())
        return inspectionFrom(result.getJSONObject("inspection"))
    }

    fun inspectionFrom(json: JSONObject): BodyInspection {
        val defects = json.optJSONArray("defects") ?: JSONArray()
        val paint = json.optJSONObject("paint")
        val findings = paint?.optJSONArray("findings") ?: JSONArray()
        val light = json.optJSONObject("lighting")
        return BodyInspection(
            id = json.text("id"),
            vin = json.text("vin"),
            panel = json.text("panel"),
            score = json.optInt("score"),
            provider = json.text("provider"),
            defects = (0 until defects.length()).mapNotNull { index ->
                defects.optJSONObject(index)?.let { item ->
                    val box = item.optJSONObject("box")
                    BodyDefect(
                        type = item.text("type"),
                        severity = item.text("severity"),
                        confidence = item.optDouble("confidence", 0.0),
                        note = item.text("note"),
                        box = DefectBox(
                            x = (box?.optDouble("x", 0.0) ?: 0.0).toFloat(),
                            y = (box?.optDouble("y", 0.0) ?: 0.0).toFloat(),
                            w = (box?.optDouble("w", 0.1) ?: 0.1).toFloat(),
                            h = (box?.optDouble("h", 0.1) ?: 0.1).toFloat(),
                        ),
                        paintMark = item.optBoolean("paintMark"),
                    )
                }
            },
            paintMatch = paint?.optInt("matchPercent") ?: 100,
            paintFindings = (0 until findings.length()).mapNotNull { index ->
                findings.optJSONObject(index)?.let {
                    PaintFinding(
                        verdict = it.text("verdict"),
                        confidence = it.optDouble("confidence", 0.0),
                        note = it.text("note"),
                    )
                }
            },
            lighting = LightingReport(
                score = light?.optInt("score") ?: 0,
                level = light?.text("level") ?: "fair",
                issues = strings(light?.optJSONArray("issues")),
                advice = strings(light?.optJSONArray("advice")),
            ),
            summary = json.text("summary"),
            retake = json.optBoolean("retake"),
        )
    }

    private fun strings(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { array.optString(it).takeIf { text -> text.isNotBlank() } }
    }

    fun scanFrom(json: JSONObject): ScanSnapshot {
        val steps = json.optJSONObject("steps")
        fun step(name: String): ScanStepResult? {
            val item = steps?.optJSONObject(name) ?: return null
            return ScanStepResult(
                headline = item.text("headline"),
                value = item.text("value"),
                confidence = item.optDouble("confidence", 0.0),
                detail = item.text("detail"),
            )
        }
        return ScanSnapshot(
            id = json.text("id"),
            step = json.optInt("step"),
            complete = json.text("status") == "complete",
            vin = json.text("vin").takeIf { it.isNotBlank() },
            plate = json.text("plate").takeIf { it.isNotBlank() },
            shape = step("shape"),
            vinStep = step("vin"),
            plateStep = step("plate"),
            report = json.optJSONObject("report")?.let { vehicleFromReport(it) },
        )
    }
}

@Suppress("unused")
private val emptyBody: RequestBody? = null
