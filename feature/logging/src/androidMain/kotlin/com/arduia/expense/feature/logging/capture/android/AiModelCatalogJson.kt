package com.arduia.expense.feature.logging.capture.android

import android.content.Context
import com.arduia.expense.feature.logging.capture.AiModelFile
import com.arduia.expense.feature.logging.capture.AiModelRelease
import org.json.JSONObject

/** The model catalog pinned in the app (asset) and the update manifest share one JSON form (TD D19). */
object AiModelCatalogJson {
    const val ASSET_NAME: String = "ai-model-catalog.json"

    data class Catalog(
        val release: AiModelRelease?,
        val updateManifestUrl: String?,
    )

    fun parse(json: String): Catalog =
        runCatching {
            val root = JSONObject(json)
            Catalog(
                release = releaseOf(root),
                updateManifestUrl = root.optString("updateManifestUrl").takeIf { it.startsWith("https://") },
            )
        }.getOrElse { Catalog(null, null) }

    fun releaseOf(root: JSONObject): AiModelRelease? {
        val files = root.optJSONArray("files") ?: return null
        return AiModelRelease(
            version = root.optString("version"),
            whatChanged = root.optString("whatChanged"),
            files =
                (0 until files.length()).map { index ->
                    val file = files.getJSONObject(index)
                    AiModelFile(
                        name = file.optString("name"),
                        url = file.optString("url"),
                        sizeBytes = file.optLong("sizeBytes"),
                        sha256 = file.optString("sha256").lowercase(),
                    )
                },
        )
    }

    fun toJson(release: AiModelRelease): String =
        JSONObject()
            .put("version", release.version)
            .put("whatChanged", release.whatChanged)
            .put(
                "files",
                org.json.JSONArray(
                    release.files.map {
                        JSONObject()
                            .put("name", it.name)
                            .put("url", it.url)
                            .put("sizeBytes", it.sizeBytes)
                            .put("sha256", it.sha256)
                    },
                ),
            ).toString()

    fun load(context: Context): Catalog =
        runCatching {
            context.assets
                .open(ASSET_NAME)
                .bufferedReader()
                .use { it.readText() }
        }.map { parse(it) }
            .getOrElse { Catalog(null, null) }
}
