package com.example.decoder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java -jar decoder-blob.jar <input-file> [output-file] [strategy]");
            System.out.println("Example: java -jar decoder-blob.jar sample-input/sample.blob decoded.txt peoplesoft");
            System.exit(1);
        }

        Path input = Path.of(args[0]);
        Path output = args.length >= 2 ? Path.of(args[1]) : Path.of("decoded-output.txt");
        String strategyName = args.length >= 3 ? args[2] : "peoplesoft";

        try {
            byte[] raw = Files.readAllBytes(input);
            BlobDecoder manager = new BlobDecoder();
            byte[] decoded = manager.getStrategy(strategyName).decode(raw);

            // Try to write as UTF-8 text if possible
            Files.write(output, decoded, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            String asText = tryAsText(decoded);
            System.out.println("Wrote decoded bytes to: " + output.toAbsolutePath());
            System.out.println("--- Decoded (UTF-8 preview) ---");
            System.out.println(asText);
        } catch (IOException e) {
            System.err.println("Error processing file: " + e.getMessage());
            System.exit(2);
        }
    }

    private static String tryAsText(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return "<empty>";
        try {
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "<binary data> (length=" + bytes.length + ")";
        }
    }
}
