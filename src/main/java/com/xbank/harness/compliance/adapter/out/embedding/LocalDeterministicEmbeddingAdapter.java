package com.xbank.harness.compliance.adapter.out.embedding;

import com.xbank.harness.compliance.application.port.out.EmbeddingPort;
import com.xbank.harness.compliance.domain.EmbeddingVector;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Deterministic local/test embedding adapter producing unit-normalized 1536-dimensional vectors.
 * Restricted strictly to {@code local} and {@code test} Spring profiles.
 */
@Component
@Profile({"local", "test"})
public class LocalDeterministicEmbeddingAdapter implements EmbeddingPort {

    @Override
    public EmbeddingVector embed(String inputText) {
        if (inputText == null || inputText.isBlank()) {
            throw new IllegalArgumentException("inputText must not be blank.");
        }
        float[] vec = new float[EmbeddingVector.EXPECTED_DIMENSIONS];
        byte[] seed = sha256(inputText.trim());
        double normSq = 0.0;
        for (int i = 0; i < vec.length; i++) {
            int blockIdx = i / 8;
            int offset = (i % 8) * 4;
            if (offset == 0 && blockIdx > 0) {
                seed = sha256(seed, blockIdx);
            }
            int bits = ByteBuffer.wrap(seed, offset, 4).getInt();
            float val = (bits / (float) Integer.MAX_VALUE);
            vec[i] = val;
            normSq += (double) val * val;
        }
        float norm = (float) Math.sqrt(normSq);
        for (int i = 0; i < vec.length; i++) {
            vec[i] = vec[i] / norm;
        }
        return new EmbeddingVector(vec);
    }

    private static byte[] sha256(String text) {
        return sha256(text.getBytes(StandardCharsets.UTF_8), 0);
    }

    private static byte[] sha256(byte[] input, int counter) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(input);
            md.update((byte) (counter >> 24));
            md.update((byte) (counter >> 16));
            md.update((byte) (counter >> 8));
            md.update((byte) counter);
            return md.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable in JVM.", e);
        }
    }
}
