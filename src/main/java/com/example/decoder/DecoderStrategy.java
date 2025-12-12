package com.example.decoder;

public interface DecoderStrategy {
    /**
     * Decode raw blob bytes into decoded bytes.
     * Implementations should try to be tolerant and return original bytes on failure.
     */
    byte[] decode(byte[] input);
}
