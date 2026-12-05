package com.abhishek.zerodroid.features.coding

import com.abhishek.zerodroid.navigation.ToolCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CodingModulesTest {
    @Test fun catalogRoutesAreUniqueAndCovered() {
        val routes = CodingModules.all.map { it.route }
        assertEquals(routes.size, routes.distinct().size)
        ToolCatalog.tools.filter { it.route != "local_ai" }.forEach {
            assertNotNull(CodingModules.find(it.route))
        }
        assertNotNull(CodingModules.find("firmware_manager"))
        assertNotNull(CodingModules.find("zhilly_companion"))
    }

    @Test fun arbitraryNavigationTargetsAreRejected() {
        assertNull(CodingModules.find("local_ai"))
        assertNull(CodingModules.find("settings"))
        assertNull(CodingModules.find("unknown"))
        assertNull(CodingModules.find(null))
    }
}
