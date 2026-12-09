package com.onlasdan.nox.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.onlasdan.nox.data.local.SearchHistoryEntity
import com.onlasdan.nox.data.model.SuggestionItem
import com.onlasdan.nox.ui.state.BrowserTab
import com.onlasdan.nox.ui.state.ExtendedFeaturesBundle
import com.onlasdan.nox.ui.theme.LocalNoxColors
import com.onlasdan.nox.ui.theme.NoxColors
import kotlinx.coroutines.delay

/** Maximum number of recent searches shown in the address edit dropdown. */
private const val MAX_ADDRESS_EDIT_RECENT_SEARCHES = 8

/**
 * Mutable state of the address edit overlay, grouped so its section helpers
 * take a single parameter instead of a long parameter list.
 *
 * The text field value and focus requester are remembered by
 * [rememberAddressEditText]; the rest is derived from the screen state and
 * actions on every composition.
 */
internal data class AddressEditState(
    val activeTab: BrowserTab?,
    val addressInput: String,
    val suggestions: List<SuggestionItem>,
    val onUpdateInput: (String) -> Unit,
    val onClear: () -> Unit,
    val onExpand: () -> Unit,
    val onSubmit: () -> Unit,
    val onCancel: () -> Unit,
    val onOpenSuggestion: (SuggestionItem, Boolean) -> Unit,
    val ext: ExtendedFeaturesBundle,
    val colors: NoxColors,
    val focusManager: FocusManager,
    val keyboardController: SoftwareKeyboardController?,
    val textFieldValue: MutableState<TextFieldValue>,
    val focusRequester: FocusRequester,
    val recentSearches: List<SearchHistoryEntity>,
    val isLoadingSuggestions: Boolean,
) {
    /**
     * Trimmed address input, used as the suggestion query.
     */
    val trimmedQuery: String
        get() = addressInput.trim()

    /**
     * Reports whether the active page card is shown: a loaded non-homepage
     * tab with a non-blank URL.
     */
    val showActivePage: Boolean
        get() = activeTab != null && !activeTab.isHomepage && activeTab.url.isNotBlank()

    /**
     * Reports whether the suggestions card is shown: suggestions exist, or a
     * query is typed while suggestions load.
     */
    val showSuggestionsCard: Boolean
        get() = suggestions.isNotEmpty() || (trimmedQuery.isNotEmpty() && isLoadingSuggestions)

    /**
     * Reports whether the dropdown has any content at all.
     */
    val hasDropdownContent: Boolean
        get() = showActivePage || recentSearches.isNotEmpty() || showSuggestionsCard
}

/**
 * Clears focus and hides the keyboard, finishing the edit interaction.
 */
internal fun AddressEditState.finishEditing() {
    focusManager.clearFocus(force = true)
    keyboardController?.hide()
}

/**
 * Finishes the edit and submits the address.
 */
internal fun AddressEditState.finishAndSubmit() {
    finishEditing()
    onSubmit()
}

/**
 * Finishes the edit and opens a suggestion, optionally in a new tab.
 */
internal fun AddressEditState.finishAndOpenSuggestion(item: SuggestionItem, openInNewTab: Boolean) {
    finishEditing()
    onOpenSuggestion(item, openInNewTab)
}

/**
 * Fills the address field with the given URL and keeps the focus for
 * further editing.
 */
internal fun AddressEditState.editUrl(url: String) {
    textFieldValue.value = TextFieldValue(text = url, selection = TextRange(url.length))
    onUpdateInput(url)
    focusRequester.requestFocus()
    keyboardController?.show()
}

/**
 * Fills the address field with a suggestion's query text.
 */
internal fun AddressEditState.fillQuery(item: SuggestionItem) {
    val fillText = item.queryText ?: return
    textFieldValue.value = TextFieldValue(text = fillText, selection = TextRange(fillText.length))
    onUpdateInput(fillText)
    focusRequester.requestFocus()
}

/**
 * Text field value and focus requester of the address edit overlay.
 */
internal data class AddressEditText(
    val textFieldValue: MutableState<TextFieldValue>,
    val focusRequester: FocusRequester,
)

/**
 * Creates the initial text field value for the address input, selecting the
 * whole address so the user can type over it immediately.
 */
@Composable
internal fun rememberAddressEditTextFieldValue(addressInput: String): MutableState<TextFieldValue> =
    remember {
        mutableStateOf(
            TextFieldValue(text = addressInput, selection = TextRange(0, addressInput.length)),
        )
    }

/**
 * Creates the address edit text state: the field value synced from the
 * address input, and the focus requester. Focus request must run post-layout
 * so BasicTextField is attached. [focusDelayMs] delays the focus/keyboard
 * request so the morph spring runs unopposed on the first frames instead of
 * blocking it with an IME show.
 */
@Composable
internal fun rememberAddressEditText(addressInput: String, focusDelayMs: Long = 0L): AddressEditText {
    val focusRequester = remember { FocusRequester() }
    val textFieldValue = rememberAddressEditTextFieldValue(addressInput)
    val lastSyncedAddressInput = remember { arrayOf(addressInput) }
    SideEffect {
        if (lastSyncedAddressInput[0] != addressInput) {
            lastSyncedAddressInput[0] = addressInput
            if (addressInput != textFieldValue.value.text) {
                textFieldValue.value =
                    TextFieldValue(text = addressInput, selection = TextRange(0, addressInput.length))
            }
        }
    }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        if (focusDelayMs > 0L) {
            delay(focusDelayMs)
        }
        focusRequester.requestFocus()
        keyboardController?.show()
    }
    return AddressEditText(textFieldValue, focusRequester)
}

/**
 * Recent searches for the address edit dropdown: the latest searches while
 * the query is empty, none otherwise.
 */
@Composable
internal fun rememberAddressRecentSearches(trimmedQuery: String): List<SearchHistoryEntity> {
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return remember(ext.state.searchHistory, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            ext.state.searchHistory.take(MAX_ADDRESS_EDIT_RECENT_SEARCHES)
        } else {
            emptyList()
        }
    }
}

/**
 * Creates the address edit overlay state from the screen state and actions.
 * [focusDelayMs] delays the focus/keyboard request so the morph spring runs
 * unopposed on the first frames.
 */
@Composable
internal fun rememberAddressEditState(
    state: BrowserScreenState,
    actions: BrowserScreenActions,
    focusDelayMs: Long = 0L,
): AddressEditState {
    val text = rememberAddressEditText(state.addressInput, focusDelayMs)
    val recentSearches = rememberAddressRecentSearches(state.addressInput.trim())
    val ext = com.onlasdan.nox.ui.state.LocalExtendedFeatures.current
    return AddressEditState(
        activeTab = state.activeTab,
        addressInput = state.addressInput,
        suggestions = state.suggestions,
        onUpdateInput = actions.onUpdateAddressInput,
        onClear = actions.onClearAddressInput,
        onExpand = actions.onExpandAddressInput,
        onSubmit = actions.onSubmitAddress,
        onCancel = actions.onCancelEditAddress,
        onOpenSuggestion = actions.onOpenSuggestion,
        ext = ext,
        colors = LocalNoxColors.current,
        focusManager = LocalFocusManager.current,
        keyboardController = LocalSoftwareKeyboardController.current,
        textFieldValue = text.textFieldValue,
        focusRequester = text.focusRequester,
        recentSearches = recentSearches,
        isLoadingSuggestions = ext.state.isLoadingSuggestions,
    )
}
