package com.octelium.client.core.cluster

import octelium.api.main.meta.v1.Metav1
import octelium.api.main.user.v1.Userv1
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UsersTest {

    private fun getStatus(
        name: String = "alice",
        displayName: String = "",
        email: String = "",
        userPicURL: String = "",
        sessionPicURL: String = "",
        clusterName: String = "",
        clusterDisplayName: String = "",
    ): Userv1.GetStatusResponse = Userv1.GetStatusResponse.newBuilder()
        .setUser(
            Userv1.GetStatusResponse.User.newBuilder()
                .setMetadata(Metav1.Metadata.newBuilder().setName(name).setDisplayName(displayName).setPicURL(userPicURL))
                .setSpec(Userv1.GetStatusResponse.User.Spec.newBuilder().setEmail(email))
        )
        .setSession(
            Userv1.GetStatusResponse.Session.newBuilder()
                .setMetadata(Metav1.Metadata.newBuilder().setName("alice-1").setPicURL(sessionPicURL))
        )
        .setCluster(
            Userv1.GetStatusResponse.Cluster.newBuilder()
                .setMetadata(Metav1.Metadata.newBuilder().setName(clusterName).setDisplayName(clusterDisplayName))
        )
        .build()

    @Test
    fun testGetUserDisplayName() {
        assertNull(getUserDisplayName(null))
        assertEquals("alice", getUserDisplayName(getStatus()))
        assertEquals("Alice Smith", getUserDisplayName(getStatus(displayName = " Alice Smith ")))
        assertNull(getUserDisplayName(getStatus(name = " ")))
    }

    @Test
    fun testGetUserEmail() {
        assertNull(getUserEmail(null))
        assertNull(getUserEmail(getStatus()))
        assertEquals("alice@example.com", getUserEmail(getStatus(email = " alice@example.com ")))
    }

    @Test
    fun testGetUserPicURL() {
        assertNull(getUserPicURL(null))
        assertNull(getUserPicURL(getStatus()))
        assertEquals("https://example.com/u.png", getUserPicURL(getStatus(userPicURL = "https://example.com/u.png")))
        assertEquals(
            "https://example.com/s.png",
            getUserPicURL(getStatus(userPicURL = "https://example.com/u.png", sessionPicURL = "https://example.com/s.png")),
        )
    }

    @Test
    fun testGetClusterDisplayName() {
        assertNull(getClusterDisplayName(null))
        assertNull(getClusterDisplayName(getStatus()))
        assertEquals("default", getClusterDisplayName(getStatus(clusterName = "default")))
        assertEquals("Production", getClusterDisplayName(getStatus(clusterName = "default", clusterDisplayName = "Production")))
    }

    @Test
    fun testGetInitials() {
        assertEquals("", getInitials(null))
        assertEquals("", getInitials(" "))
        assertEquals("A", getInitials("alice"))
        assertEquals("AS", getInitials("Alice Smith"))
        assertEquals("JD", getInitials("john.doe@example.com"))
        assertEquals("ÉL", getInitials("élodie laurent"))
    }
}
