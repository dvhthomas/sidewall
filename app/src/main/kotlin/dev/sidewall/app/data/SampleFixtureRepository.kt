package dev.sidewall.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import dev.sidewall.core.CanonicalFixture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Loads the 14 canonical tire sidewall test photos bundled in `assets/samples/`
 * so the user can test and benchmark local AI engines right on their Pixel phone.
 */
class SampleFixtureRepository(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun loadFixtures(): List<CanonicalFixture> = withContext(Dispatchers.IO) {
        val text = context.assets.open("samples/manifest.json").bufferedReader().use { it.readText() }
        json.decodeFromString<List<CanonicalFixture>>(text)
    }

    suspend fun loadBitmap(fixture: CanonicalFixture): Bitmap = withContext(Dispatchers.IO) {
        context.assets.open("samples/${fixture.file}").use { stream ->
            BitmapFactory.decodeStream(stream)
                ?: error("Failed to decode sample asset ${fixture.file}")
        }
    }
}
