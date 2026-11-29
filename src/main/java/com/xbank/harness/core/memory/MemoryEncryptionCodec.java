package com.xbank.harness.core.memory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Encrypts and decrypts persisted agent memory payloads at rest using AES-256-GCM.
 * Encrypted payloads are prefixed with {@link #PREFIX} and fail closed on any tampering,
 * corruption, missing prefix, or key mismatch.
 */
@Component
public class MemoryEncryptionCodec {

    public static final String PREFIX = "ENC:v1:";
    public static final String ENV_KEY_NAME = "XBANK_MEMORY_ENCRYPTION_KEY";

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_LENGTH_BYTES = 32;
    private static final int IV_LENGTH_BYTES = 12;
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final String DETERMINISTIC_DEV_SEED = "xbank-harness-local-dev-memory-encryption-key-v1";

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public MemoryEncryptionCodec() {
        this(System.getenv(ENV_KEY_NAME));
    }

    @Autowired
    public MemoryEncryptionCodec(
            @Value("${xbank.memory.encryption.key:${XBANK_MEMORY_ENCRYPTION_KEY:}}") String configuredKeyBase64) {
        this.secretKey = resolveKey(configuredKeyBase64);
    }

    public MemoryEncryptionCodec(byte[] rawKeyBytes) {
        if (rawKeyBytes == null || rawKeyBytes.length != KEY_LENGTH_BYTES) {
            throw new IllegalArgumentException("AES-256 encryption key must be exactly 32 bytes.");
        }
        this.secretKey = new SecretKeySpec(rawKeyBytes.clone(), ALGORITHM);
    }

    public String encrypt(String plaintext) {
        String safePlaintext = plaintext == null ? "" : plaintext;
        byte[] iv = new byte[IV_LENGTH_BYTES];
        secureRandom.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] ciphertext = cipher.doFinal(safePlaintext.getBytes(StandardCharsets.UTF_8));

            ByteBuffer combined = ByteBuffer.allocate(iv.length + ciphertext.length);
            combined.put(iv);
            combined.put(ciphertext);
            return PREFIX + Base64.getEncoder().encodeToString(combined.array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to encrypt memory payload with AES-256-GCM", e);
        }
    }

    public String decrypt(String payload) {
        if (payload == null || !payload.startsWith(PREFIX)) {
            throw new IllegalStateException("Refusing to read unencrypted or unrecognized memory payload (missing ENC:v1: prefix).");
        }
        String encoded = payload.substring(PREFIX.length()).trim();
        byte[] combined;
        try {
            combined = Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Corrupted base64 memory ciphertext.", e);
        }

        int minLength = IV_LENGTH_BYTES + (GCM_TAG_LENGTH_BITS / 8);
        if (combined.length < minLength) {
            throw new IllegalStateException("Truncated or corrupted memory ciphertext.");
        }

        byte[] iv = new byte[IV_LENGTH_BYTES];
        byte[] ciphertext = new byte[combined.length - IV_LENGTH_BYTES];
        System.arraycopy(combined, 0, iv, 0, IV_LENGTH_BYTES);
        System.arraycopy(combined, IV_LENGTH_BYTES, ciphertext, 0, ciphertext.length);

        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to authenticate/decrypt persisted memory payload (possible tampering or key mismatch).", e);
        }
    }

    private SecretKey resolveKey(String configuredKeyBase64) {
        String candidate = configuredKeyBase64;
        if (candidate == null || candidate.isBlank()) {
            candidate = System.getenv(ENV_KEY_NAME);
        }
        if (candidate == null || candidate.isBlank()) {
            return new SecretKeySpec(deriveDeterministicDevKey(), ALGORITHM);
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(candidate.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(ENV_KEY_NAME + " must be valid Base64.", e);
        }
        if (decoded.length != KEY_LENGTH_BYTES) {
            throw new IllegalArgumentException(
                    ENV_KEY_NAME + " must decode to exactly 32 bytes (256 bits), got " + decoded.length + " bytes.");
        }
        return new SecretKeySpec(decoded, ALGORITHM);
    }

    private byte[] deriveDeterministicDevKey() {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(DETERMINISTIC_DEV_SEED.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is required to derive local dev encryption key", e);
        }
    }
}
