package com.onlasdan.nox.ui.viewmodel

import java.util.Locale

/**
 * Builds a default tab group name that does not collide with existing names.
 *
 * The first candidate starts at `existingNames.size + 1`; candidates increment
 * until one of the formatted names is unused. Matching is trimmed and
 * case-insensitive so a user-customized spelling does not create a duplicate.
 * @param existingNames the names of the existing groups.
 * @param formatName formats a 1-based candidate number with the stored locale.
 */
internal fun uniqueDefaultTabGroupName(existingNames: List<String>, formatName: (Int) -> String): String {
    val usedNames = existingNames.map { name -> name.trim().lowercase(Locale.ROOT) }.toSet()
    var index = existingNames.size + 1
    while (true) {
        val candidate = formatName(index).trim()
        if (candidate.lowercase(Locale.ROOT) !in usedNames) {
            return candidate
        }
        index += 1
    }
}
