package com.xbank.harness.core.memory;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MemoryEncryptionCodecTest {

    @Test
    void encryptsWithVersionedPrefixAndRoundTripsPlaintext() {
        MemoryEncryptionCodec codec = new MemoryEncryptionCodec("");
        String plaintext = "Architecture context for account balance flow";

        String encrypted = codec.encrypt(plaintext);

        assertTrue(encrypted.startsWith(MemoryEncryptionCodec.PREFIX));
        assertFalse(encrypted.contains("Architecture context"));
        assertEquals(plaintext, codec.decrypt(encrypted));
    }

    @Test
    void usesUniqueRandomIvPerEncryption() {
        MemoryEncryptionCodec codec = new MemoryEncryptionCodec("");
        String plaintext = "repeatable payload";

        String first = codec.encrypt(plaintext);
        String second = codec.encrypt(plaintext);

        assertNotEquals(first, second);
        assertEquals(plaintext, codec.decrypt(first));
        assertEquals(plaintext, codec.decrypt(second));
    }

    @Test
    void acceptsValidBase64Aes256KeyAndRejectsWrongKeyOnDecrypt() {
        byte[] keyA = new byte[32];
        byte[] keyB = new byte[32];
        new SecureRandom().nextBytes(keyA);
        new SecureRandom().nextBytes(keyB);

        MemoryEncryptionCodec codecA = new MemoryEncryptionCodec(Base64.getEncoder().encodeToString(keyA));
        MemoryEncryptionCodec codecB = new MemoryEncryptionCodec(Base64.getEncoder().encodeToString(keyB));

        String ciphertext = codecA.encrypt("secret architectural state");
        assertEquals("secret architectural state", codecA.decrypt(ciphertext));
        assertThrows(IllegalStateException.class, () -> codecB.decrypt(ciphertext));
    }

    @Test
    void failsFastOnInvalidConfiguredKeyLength() {
        String shortKey = Base64.getEncoder().encodeToString("too-short-key".getBytes(StandardCharsets.UTF_8));
        assertThrows(IllegalArgumentException.class, () -> new MemoryEncryptionCodec(shortKey));
    }

    @Test
    void failsClosedOnMissingPrefixOrTamperedCiphertext() {
        MemoryEncryptionCodec codec = new MemoryEncryptionCodec("");
        String encrypted = codec.encrypt("trusted payload");

        assertThrows(IllegalStateException.class, () -> codec.decrypt("plaintext without prefix"));

        String body = encrypted.substring(MemoryEncryptionCodec.PREFIX.length());
        byte[] raw = Base64.getDecoder().decode(body);
        raw[raw.length - 1] ^= 0x01;
        String tampered = MemoryEncryptionCodec.PREFIX + Base64.getEncoder().encodeToString(raw);

        assertThrows(IllegalStateException.class, () -> codec.decrypt(tampered));
    }

    @Test
    void handlesRawByteKeyConstructorsNullPlaintextAndCorruptedPayloads() {
        byte[] validRawKey = new byte[32];
        new SecureRandom().nextBytes(validRawKey);
        MemoryEncryptionCodec rawCodec = new MemoryEncryptionCodec(validRawKey);
        MemoryEncryptionCodec defaultCodec = new MemoryEncryptionCodec();

        assertEquals("", rawCodec.decrypt(rawCodec.encrypt(null)));
        assertEquals("ok", defaultCodec.decrypt(defaultCodec.encrypt("ok")));

        assertThrows(IllegalArgumentException.class, () -> new MemoryEncryptionCodec((byte[]) null));
        assertThrows(IllegalArgumentException.class, () -> new MemoryEncryptionCodec(new byte[16]));
        assertThrows(IllegalArgumentException.class, () -> new MemoryEncryptionCodec("not!valid!base64"));

        assertThrows(IllegalStateException.class, () -> rawCodec.decrypt(MemoryEncryptionCodec.PREFIX + "%%%"));
        String tooShort = Base64.getEncoder().encodeToString(new byte[]{1, 2, 3});
        assertThrows(IllegalStateException.class, () -> rawCodec.decrypt(MemoryEncryptionCodec.PREFIX + tooShort));
    }
}
