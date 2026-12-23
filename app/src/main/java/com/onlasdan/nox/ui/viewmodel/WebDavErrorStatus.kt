package com.onlasdan.nox.ui.viewmodel

import android.app.Application
import androidx.annotation.StringRes
import com.onlasdan.nox.data.repository.NoxRepository
import com.onlasdan.nox.ui.error.NoxErrorArea
import com.onlasdan.nox.ui.error.NoxErrorDiagnostics
import com.onlasdan.nox.ui.error.UserErrorSpec
import com.onlasdan.nox.ui.error.localized
import com.onlasdan.nox.ui.error.redactUrlsInText

/** Records WebDAV errors and resolves their localized messages. */
internal class WebDavErrorStatus(
    private val application: Application,
    private val repository: NoxRepository,
) {
    /** Records [spec] and returns its localized message. */
    fun error(spec: UserErrorSpec): String {
        record(spec)
        return spec.localized(context = application, language = repository.settings.value.language)
    }

    /** Records [spec] and returns its localized status code, safe arguments and message. */
    fun status(spec: UserErrorSpec): WebDavStatus =
        webDavStatusFromSpec(
            spec = spec,
            message = error(spec),
        )

    /** Records a classified message and returns it as a structured status without arguments. */
    fun messageStatus(
        @StringRes messageRes: Int,
        code: String,
    ): WebDavStatus =
        WebDavStatus(
            code = code,
            message = message(messageRes = messageRes, code = code),
        )

    /** Records a classified message with [code] and returns its localized text. */
    fun message(
        @StringRes messageRes: Int,
        code: String,
        technicalDetail: String = code,
    ): String =
        error(
            UserErrorSpec(
                messageRes = messageRes,
                technicalDetail = redactUrlsInText(technicalDetail),
                code = code,
            ),
        )

    /** Records [spec] without resolving its message. */
    fun record(spec: UserErrorSpec) {
        NoxErrorDiagnostics.record(area = NoxErrorArea.WEBDAV, spec = spec)
    }
}
