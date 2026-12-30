package dev.sidewall.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PhotoZoomTransformTest {

    @Test
    fun `pinch zoom scales up around center and clamps to max scale`() {
        val initial = PhotoZoomState()
        val zoomed = PhotoZoomTransform.applyTransform(
            current = initial,
            zoomChange = 2f,
            panX = 0f,
            panY = 0f,
            centroidX = 500f,
            centroidY = 500f,
            viewportWidth = 1000f,
            viewportHeight = 1000f
        )
        assertEquals(2f, zoomed.scale, 0.001f)
        assertEquals(0f, zoomed.offsetX, 0.001f)
        assertEquals(0f, zoomed.offsetY, 0.001f)
        assertTrue(zoomed.isZoomed)

        val maxed = PhotoZoomTransform.applyTransform(
            current = zoomed,
            zoomChange = 10f,
            panX = 0f,
            panY = 0f,
            centroidX = 500f,
            centroidY = 500f,
            viewportWidth = 1000f,
            viewportHeight = 1000f
        )
        assertEquals(PhotoZoomTransform.MAX_SCALE, maxed.scale, 0.001f)
    }

    @Test
    fun `pinch zoom below 1x resets cleanly to identity`() {
        val zoomed = PhotoZoomState(scale = 2f, offsetX = 120f, offsetY = -80f)
        val reset = PhotoZoomTransform.applyTransform(
            current = zoomed,
            zoomChange = 0.4f,
            panX = 30f,
            panY = -20f,
            centroidX = 500f,
            centroidY = 500f,
            viewportWidth = 1000f,
            viewportHeight = 1000f
        )
        assertEquals(PhotoZoomState(), reset)
        assertFalse(reset.isZoomed)
    }

    @Test
    fun `pan while zoomed clamps offset to viewport bounds`() {
        val zoomed = PhotoZoomState(scale = 2f, offsetX = 0f, offsetY = 0f)
        val panned = PhotoZoomTransform.applyTransform(
            current = zoomed,
            zoomChange = 1f,
            panX = 2000f,
            panY = -2000f,
            centroidX = 500f,
            centroidY = 500f,
            viewportWidth = 1000f,
            viewportHeight = 800f
        )
        // At 2x scale, maxOffsetX = 1000*(2-1)/2 = 500, maxOffsetY = 800*(2-1)/2 = 400
        assertEquals(500f, panned.offsetX, 0.001f)
        assertEquals(-400f, panned.offsetY, 0.001f)
    }

    @Test
    fun `pinch around off-center centroid shifts image toward centroid`() {
        val zoomed = PhotoZoomTransform.applyTransform(
            current = PhotoZoomState(),
            zoomChange = 2f,
            panX = 0f,
            panY = 0f,
            centroidX = 750f,
            centroidY = 250f,
            viewportWidth = 1000f,
            viewportHeight = 1000f
        )
        assertEquals(2f, zoomed.scale, 0.001f)
        assertEquals(-250f, zoomed.offsetX, 0.001f)
        assertEquals(250f, zoomed.offsetY, 0.001f)
    }

    @Test
    fun `double tap zooms in around tapped point and second double tap resets`() {
        val zoomedIn = PhotoZoomTransform.toggleDoubleTap(
            current = PhotoZoomState(),
            tapX = 700f,
            tapY = 400f,
            viewportWidth = 1000f,
            viewportHeight = 1000f
        )
        assertEquals(PhotoZoomTransform.DOUBLE_TAP_SCALE, zoomedIn.scale, 0.001f)
        assertTrue(zoomedIn.isZoomed)
        assertEquals(-300f, zoomedIn.offsetX, 0.001f)
        assertEquals(150f, zoomedIn.offsetY, 0.001f)

        val reset = PhotoZoomTransform.toggleDoubleTap(
            current = zoomedIn,
            tapX = 500f,
            tapY = 500f,
            viewportWidth = 1000f,
            viewportHeight = 1000f
        )
        assertEquals(PhotoZoomState(), reset)
    }

    @Test
    fun `invalid non-positive or NaN zoomChange and zero viewport are handled safely`() {
        val unchanged = PhotoZoomTransform.applyTransform(
            current = PhotoZoomState(scale = 2f),
            zoomChange = Float.NaN,
            panX = 0f,
            panY = 0f,
            centroidX = 500f,
            centroidY = 500f,
            viewportWidth = 1000f,
            viewportHeight = 1000f
        )
        assertEquals(2f, unchanged.scale, 0.001f)

        val zeroViewport = PhotoZoomTransform.clampOffset(
            scale = 2f,
            offsetX = 100f,
            offsetY = 100f,
            viewportWidth = 0f,
            viewportHeight = 0f
        )
        assertEquals(0f, zeroViewport.offsetX, 0.001f)
        assertEquals(0f, zeroViewport.offsetY, 0.001f)
    }
}
