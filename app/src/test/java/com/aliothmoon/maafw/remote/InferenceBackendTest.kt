package com.aliothmoon.maafw.remote

import com.aliothmoon.maafw.maa.MaaInferenceExecutionProvider
import com.aliothmoon.maafw.runner.PrepareFailureCode
import com.aliothmoon.maafw.runner.RunPlanPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InferenceBackendTest {

    private val plan = RunPlanPayload(
        resourcePaths = listOf("/pi/base"),
        screenWidth = 720,
        screenHeight = 1280,
        tasks = emptyList(),
    )

    @Test
    fun `switch off leaves the framework default alone`() {
        var writes = 0

        val failure = selectInferenceBackend(ncnn = false) {
            writes++
            true
        }

        assertNull(failure)
        assertEquals(0, writes)
    }

    @Test
    fun `switch on selects the NCNN provider`() {
        val providers = mutableListOf<Int>()

        val failure = selectInferenceBackend(ncnn = true) {
            providers += it
            true
        }

        assertNull(failure)
        assertEquals(listOf(MaaInferenceExecutionProvider.NCNN), providers)
    }

    @Test
    fun `a framework without NCNN fails the run instead of falling back`() {
        val failure = selectInferenceBackend(ncnn = true) { false }

        assertEquals(PrepareFailureCode.INFERENCE_BACKEND, failure?.first)
    }

    @Test
    fun `the resource is reused only when paths and backend both match`() {
        assertTrue(canReuseResource(listOf("/pi/base"), true, plan))

        // the framework refuses to switch to or from NCNN once loading has started
        assertFalse(canReuseResource(listOf("/pi/base"), false, plan))
        assertFalse(canReuseResource(listOf("/pi/base"), null, plan))
        assertFalse(canReuseResource(listOf("/pi/base"), true, plan.copy(ncnnInference = false)))
        assertFalse(canReuseResource(listOf("/pi/other"), true, plan))
        assertFalse(canReuseResource(null, true, plan))
    }
}
