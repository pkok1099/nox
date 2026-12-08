package com.onlasdan.nox.data.repository

import kotlinx.serialization.json.Json

/** The shared JSON codec for repository backup payloads. */
internal val repositoryJson: Json =
    Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
