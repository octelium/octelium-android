package com.octelium.client.core.cluster

import octelium.api.main.user.v1.Userv1
import java.util.Locale

fun getUserDisplayName(arg: Userv1.GetStatusResponse?): String? {
    val metadata = arg?.user?.metadata ?: return null
    return metadata.displayName.trim().ifEmpty { metadata.name.trim() }.ifEmpty { null }
}

fun getUserEmail(arg: Userv1.GetStatusResponse?): String? = arg?.user?.spec?.email?.trim()?.ifEmpty { null }

fun getUserPicURL(arg: Userv1.GetStatusResponse?): String? {
    if (arg == null) {
        return null
    }

    return arg.session.metadata.picURL.ifEmpty { arg.user.metadata.picURL }.ifEmpty { null }
}

fun getClusterDisplayName(arg: Userv1.GetStatusResponse?): String? {
    val metadata = arg?.cluster?.metadata ?: return null
    return metadata.displayName.trim().ifEmpty { metadata.name.trim() }.ifEmpty { null }
}

fun getInitials(name: String?): String = name.orEmpty()
    .split(Regex("[\\s._@-]+"))
    .filter { it.isNotEmpty() }
    .take(2)
    .joinToString("") { String(Character.toChars(it.codePointAt(0))) }
    .uppercase(Locale.ROOT)
