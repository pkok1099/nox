package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.ui.state.NoxRoute

/**
 * Edits the address bar input and its expanded state.
 */
internal class AddressBarHandler(private val state: BrowserState) {
    /**
     * Performs the begin edit address operation.
     * @param fromHomeSearch the from home search.
     */
    public fun beginEditAddress(fromHomeSearch: Boolean = false) {
        if (state.isEditingAddressMutable.value) {
            return
        }
        val current = state.activeTab.value
        val hasEditableUrl = current != null && !current.isHomepage && current.url.isNotBlank()
        state.addressInputMutable.value =
            if (hasEditableUrl) {
                current?.url.orEmpty()
            } else {
                ""
            }
        state.isExpandedUrlMutable.value = false
        state.isEditingAddressMutable.value = true
        state.collapsePillPanel()
        if (fromHomeSearch) {
            state.navigateEventMutable.value = NoxRoute.Browser
        }
    }

    /**
     * Updates the address input.
     * @param text the text.
     */
    public fun updateAddressInput(text: String) {
        state.addressInputMutable.value = text
    }

    /**
     * Deletes the address input.
     */
    public fun clearAddressInput() {
        state.addressInputMutable.value = ""
    }

    /**
     * Toggles the expand address input.
     */
    public fun toggleExpandAddressInput() {
        val current = state.activeTab.value ?: return
        state.isExpandedUrlMutable.value = !state.isExpandedUrlMutable.value
        if (!current.isHomepage && current.url.isNotBlank()) {
            state.addressInputMutable.value =
                if (state.isExpandedUrlMutable.value) {
                    current.url
                } else {
                    "https://${current.domain}"
                }
        }
    }

    /**
     * Performs the cancel edit address operation.
     */
    public fun cancelEditAddress() {
        state.isEditingAddressMutable.value = false
        state.isExpandedUrlMutable.value = false
    }
}
