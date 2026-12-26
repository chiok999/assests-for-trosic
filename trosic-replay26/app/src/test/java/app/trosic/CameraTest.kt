package app.trosic

import app.trosic.engine.at
import app.trosic.engine.front
import org.junit.Assert.assertEquals
import org.junit.Test

class CameraTest {
    /** At z = 0 a front camera maps the layout grid onto itself. */
    @Test fun frontCameraMatchesLayout() {
        for (fov in listOf(24.0, 26.0, 30.0, 32.0, 34.0)) {
            for ((px, py) in listOf(540.0 to 960.0, 540.0 to 790.0, 100.0 to 1700.0)) {
                val (x, y) = front(fov).project(at(px, py))
                assertEquals(px, x, .05)
                assertEquals(py, y, .05)
            }
        }
    }

    @Test fun projectionDoesNotDependOnOutputSize() {
        val camera = front(30.0, yaw = .2)
        val full = camera.project(at(200.0, 400.0))
        val half = camera.project(at(200.0, 400.0), 540.0, 960.0)
        assertEquals(full.first / 2, half.first, 1e-6)
        assertEquals(full.second / 2, half.second, 1e-6)
    }
}
