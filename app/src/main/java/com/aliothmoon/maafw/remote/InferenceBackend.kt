package com.aliothmoon.maafw.remote

import com.aliothmoon.maafw.maa.MaaInferenceExecutionProvider
import com.aliothmoon.maafw.runner.PrepareFailureCode
import com.aliothmoon.maafw.runner.RunPlanPayload

/**
 * Whether the resource built for [loadedPaths] with the NCNN switch at [loadedNcnn] can serve [payload].
 *
 * The framework refuses to switch to or from NCNN once resource loading has started, so a different
 * backend always means a rebuilt resource, even when every path is unchanged.
 */
internal fun canReuseResource(
    loadedPaths: List<String>?,
    loadedNcnn: Boolean?,
    payload: RunPlanPayload,
): Boolean = loadedPaths != null && loadedNcnn == payload.ncnnInference && loadedPaths == payload.resourcePaths

/**
 * Selects the inference backend of a resource that has just been created and loaded with nothing yet.
 *
 * NCNN is never picked by `Auto`, so the switch being on has to say so explicitly, before the first
 * `MaaResourcePost*`. [setProvider] writes `MaaResOption_InferenceExecutionProvider` and reports whether the
 * framework took it. Returns null when the resource is ready, otherwise the `PrepareFailureCode` and a
 * logcat-only detail. A framework built without NCNN rejects the option: that fails the run rather than
 * silently running onnxruntime against a PI that ships ncnn models only.
 */
internal fun selectInferenceBackend(
    ncnn: Boolean,
    setProvider: (Int) -> Boolean,
): Pair<String, String>? {
    if (!ncnn) return null

    val accepted = setProvider(MaaInferenceExecutionProvider.NCNN)
    return if (accepted) {
        null
    } else {
        PrepareFailureCode.INFERENCE_BACKEND to "MaaResourceSetOption(InferenceExecutionProvider=NCNN) rejected"
    }
}
