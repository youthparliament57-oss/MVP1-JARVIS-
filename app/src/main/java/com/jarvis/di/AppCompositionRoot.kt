package com.jarvis.di

import android.content.Context
import com.example.BuildConfig
import com.jarvis.adapters.android.AndroidSpeechAdapter
import com.jarvis.adapters.android.AndroidTtsAdapter
import com.jarvis.adapters.gemini.GeminiRestLlmProvider
import com.jarvis.core.capability.CapabilityRegistry
import com.jarvis.core.engine.JarvisEngine
import com.jarvis.core.memory.InMemorySessionContext
import com.jarvis.core.ports.ModelProvider
import com.jarvis.tools.CalculatorCapability
import com.jarvis.tools.SystemTimeCapability

/**
 * Pure Kotlin Composition Root managing application singletons and dependencies.
 */
class AppCompositionRoot(private val context: Context) {

    val capabilityRegistry: CapabilityRegistry by lazy {
        CapabilityRegistry().apply {
            register(CalculatorCapability())
            register(SystemTimeCapability())
        }
    }

    val modelProvider: ModelProvider by lazy {
        val apiKey = BuildConfig.GEMINI_API_KEY
        GeminiRestLlmProvider(apiKey = apiKey)
    }

    val sessionContext: InMemorySessionContext by lazy {
        InMemorySessionContext()
    }

    val audioInputPort by lazy {
        AndroidSpeechAdapter(context)
    }

    val audioOutputPort by lazy {
        AndroidTtsAdapter(context)
    }

    val jarvisEngine: JarvisEngine by lazy {
        JarvisEngine(
            modelProvider = modelProvider,
            capabilityRegistry = capabilityRegistry,
            sessionContext = sessionContext,
            audioInputPort = audioInputPort,
            audioOutputPort = audioOutputPort,
            maxToolIterations = 5
        )
    }
}
