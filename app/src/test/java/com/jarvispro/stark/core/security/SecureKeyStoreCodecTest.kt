package com.jarvispro.stark.core.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SecureKeyStoreCodecTest {

    @Test
    fun blobRoundTripsIvAndCiphertext() {
        val iv = ByteArray(12) { it.toByte() }
        val ciphertext = byteArrayOf(1, 2, 3, 4, 5)

        val decoded = requireNotNull(decodeBlob(encodeBlob(iv, ciphertext)))

        assertArrayEquals(iv, decoded.iv)
        assertArrayEquals(ciphertext, decoded.ciphertext)
    }

    @Test
    fun blobWithoutSeparatorIsRejected() {
        assertNull(decodeBlob("not-a-blob"))
    }

    @Test
    fun blobWithWrongIvLengthIsRejected() {
        assertNull(decodeBlob(encodeBlob(ByteArray(8), byteArrayOf(1))))
    }

    @Test
    fun blobWithInvalidBase64IsRejected() {
        assertNull(decodeBlob("!!!:???"))
    }

    @Test
    fun blobWithEmptyCiphertextIsRejected() {
        assertNull(decodeBlob(encodeBlob(ByteArray(12), ByteArray(0))))
    }
}