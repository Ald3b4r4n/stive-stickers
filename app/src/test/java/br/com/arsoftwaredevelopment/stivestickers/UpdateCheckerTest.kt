package br.com.arsoftwaredevelopment.stivestickers

import br.com.arsoftwaredevelopment.stivestickers.update.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test fun newerPatch() = assertTrue(UpdateChecker.compare("1.0.1", "1.0.0") > 0)
    @Test fun newerMinorBeatsPatch() = assertTrue(UpdateChecker.compare("1.1.0", "1.0.9") > 0)
    @Test fun multiDigit() = assertTrue(UpdateChecker.compare("1.10.0", "1.9.0") > 0)
    @Test fun equalIgnoresSuffix() = assertEquals(0, UpdateChecker.compare("1.0.0", "1.0.0-debug"))
    @Test fun older() = assertTrue(UpdateChecker.compare("0.9.0", "1.0.0") < 0)
}
