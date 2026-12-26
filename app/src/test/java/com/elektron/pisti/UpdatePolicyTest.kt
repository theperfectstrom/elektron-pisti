package com.elektron.pisti

import com.elektron.pisti.update.UpdateArtifact
import com.elektron.pisti.update.UpdatePolicy
import com.elektron.pisti.update.UpdateRelease
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {
    private val cert = "a".repeat(64)
    private val artifact = UpdateArtifact("releases/1.2.0.apk", "b".repeat(64), 1000, cert)
    private fun release(code: Int = 20, minimum: Int = 0, artifacts: List<UpdateArtifact> = listOf(artifact)) =
        UpdateRelease(code, "1.2.0", minimum, listOf("Yenilikler"), artifacts)

    @Test
    fun newerReleaseWithSameCertificateIsOffered() {
        val offer = UpdatePolicy.offer(true, release(), installedCode = 11, certificates = setOf(cert))
        assertEquals("https://elektron-oyunlar.vercel.app/pisti/releases/1.2.0.apk", offer?.artifact?.url)
        assertFalse(offer!!.required)
    }

    @Test
    fun nothingIsOfferedWhenDisabledOlderOrSignedDifferently() {
        assertNull(UpdatePolicy.offer(false, release(), 11, setOf(cert)))
        assertNull(UpdatePolicy.offer(true, release(code = 11), 11, setOf(cert)))
        assertNull(UpdatePolicy.offer(true, release(), 11, setOf("c".repeat(64))))
    }

    @Test
    fun belowMinimumIsRequired() {
        assertTrue(UpdatePolicy.offer(true, release(minimum = 15), 11, setOf(cert))!!.required)
    }

    @Test(expected = IllegalArgumentException::class)
    fun foreignHostIsRejected() {
        UpdatePolicy.artifactUrl("https://evil.example/pisti/releases/x.apk")
    }

    @Test(expected = IllegalArgumentException::class)
    fun otherAppFolderIsRejected() {
        UpdatePolicy.artifactUrl("../66/releases/x.apk")
    }

    @Test
    fun archiveMustMatchPackageVersionAndSignature() {
        val ok = UpdatePolicy.archiveAllowed("p", "p", 20, 20, 11, setOf(cert), setOf(cert), cert)
        assertTrue(ok)
        assertFalse(UpdatePolicy.archiveAllowed("p", "p", 20, 20, 11, setOf("d".repeat(64)), setOf(cert), cert))
        assertFalse(UpdatePolicy.archiveAllowed("x", "p", 20, 20, 11, setOf(cert), setOf(cert), cert))
    }
}
