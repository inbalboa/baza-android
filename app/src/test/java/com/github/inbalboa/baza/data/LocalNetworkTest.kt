package com.github.inbalboa.baza.data

import com.github.inbalboa.baza.data.git.isOnLocalNetwork
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalNetworkTest {

    @Test
    fun localAddressesNeedThePermission() {
        listOf(
            " git://192.168.1.5:9418/notes.git ", // GitPane passes the field's text untrimmed
            "http://10.0.2.2:3000/notes.git", "https://172.16.0.9/n.git", "https://169.254.1.1/n.git",
            "https://[fd12::3]/n.git", "https://[fe80::1]/n.git", "git@nas.local:n.git"
        ).forEach { assertTrue(it, isOnLocalNetwork(it)) }
        listOf("https://8.8.8.8/n.git", "https://[2001:db8::1]/n.git", "", "not a url")
            .forEach { assertFalse(it, isOnLocalNetwork(it)) }
    }
}
