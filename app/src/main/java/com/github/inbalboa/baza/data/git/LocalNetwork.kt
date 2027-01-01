package com.github.inbalboa.baza.data.git

import org.eclipse.jgit.transport.URIish
import java.net.Inet6Address
import java.net.InetAddress

/**
 * Whether [remoteUrl] points into the local network, which Android 17 only lets apps reach with
 * ACCESS_LOCAL_NETWORK. Host names are resolved, so call this off the main thread.
 */
fun isOnLocalNetwork(remoteUrl: String): Boolean {
    val host = hostOf(remoteUrl) ?: return false
    if (host.endsWith(".local", ignoreCase = true)) return true
    val addresses = runCatching { InetAddress.getAllByName(host) }.getOrNull() ?: return false
    return addresses.any {
        it.isSiteLocalAddress || it.isLinkLocalAddress ||
                (it is Inet6Address && (it.address[0].toInt() and 0xfe) == 0xfc) // fc00::/7
    }
}

private fun hostOf(remoteUrl: String): String? =
    runCatching { URIish(remoteUrl.trim()).host }.getOrNull()?.removeSurrounding("[", "]")?.takeIf { it.isNotEmpty() }
