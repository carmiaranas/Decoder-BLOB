# Decoder BLOB

Small Java framework for decoding BLOBs (PeopleSoft-style input). This project provides a pluggable decoder framework and a sample `PeopleSoftDecoder` implementation that attempts base64 decoding and gzip decompression.

Build

1. Ensure you have Maven and JDK 11+ installed.
2. From the project root run:

```powershell
mvn -U -DskipTests package
```

This produces `target/decoder-blob-0.1.0-jar-with-dependencies.jar`.

Usage

```powershell
# Run with input file; output file and strategy optional
java -jar target/decoder-blob-0.1.0-jar-with-dependencies.jar sample-input/sample.blob decoded.txt peoplesoft
```

Strategies

- `peoplesoft` (default): base64 -> gzip heuristics
- `identity`: returns original bytes

Extending

Implement `com.example.decoder.DecoderStrategy` and register it with `BlobDecoder.register(name, strategy)`.

Sample input

See `sample-input/sample.blob` for a tiny base64 sample you can try.