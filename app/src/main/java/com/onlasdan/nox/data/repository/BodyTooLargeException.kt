package com.onlasdan.nox.data.repository

/** Raised when a remote or user-supplied body exceeds its size budget. */
internal class BodyTooLargeException(message: String) : Exception(message)
