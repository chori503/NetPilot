package com.chori503.netpilot.domain.access

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AccessActionTest {

    @Test
    fun `inverse undoes the action on the same rule type`() {
        AccessAction.entries.forEach { action ->
            assertEquals(action, action.inverse.inverse)
            assertEquals(action.ruleType, action.inverse.ruleType)
            assertNotEquals(action.ruleShouldExistAfter, action.inverse.ruleShouldExistAfter)
        }
    }
}
