package com.jarsolutions.identity.issuance.application.port.out;

/** Encrypts private keys at rest. */
public interface PrivateKeyCipherPort {

    String encrypt(String plainPrivateKey);

    String decrypt(String encryptedPrivateKey);
}
