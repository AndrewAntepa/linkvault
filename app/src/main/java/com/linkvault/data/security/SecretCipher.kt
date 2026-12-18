package com.linkvault.data.security

/** Encrypts and decrypts small secrets before they are persisted on disk. */
interface SecretCipher {

    fun encrypt(plaintext: String): String

    /** Throws if the value is malformed or cannot be decrypted with the current key. */
    fun decrypt(ciphertext: String): String
}
