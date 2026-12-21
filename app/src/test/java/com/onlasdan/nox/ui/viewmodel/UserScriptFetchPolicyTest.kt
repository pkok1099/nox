package com.onlasdan.nox.ui.viewmodel

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Verifies fetched userscript bodies are persisted only when they carry content. */
public class UserScriptFetchPolicyTest {
    /** Verifies a failed fetch (null) is rejected. */
    @Test
    public fun `null fetched body is rejected`() {
        assertFalse(shouldPersistUserScriptFetchedBody(fetched = null))
    }

    /** Verifies an empty fetched body is rejected. */
    @Test
    public fun `empty fetched body is rejected`() {
        assertFalse(shouldPersistUserScriptFetchedBody(fetched = ""))
    }

    /** Verifies a whitespace-only fetched body is rejected. */
    @Test
    public fun `blank fetched body is rejected`() {
        assertFalse(shouldPersistUserScriptFetchedBody(fetched = " \n\t "))
    }

    /** Verifies a fetched body with actual userscript code is persisted. */
    @Test
    public fun `valid fetched body is persisted`() {
        assertTrue(shouldPersistUserScriptFetchedBody(fetched = "// ==UserScript==\nconsole.log('ok')\n"))
    }
}
