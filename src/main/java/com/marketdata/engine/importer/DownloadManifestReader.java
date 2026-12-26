
package com.marketdata.engine.importer;

import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class DownloadManifestReader {

    private final ObjectMapper objectMapper;

    @Value("${market-data.importer.manifest}")
    private String manifestPath;

    public DownloadManifestReader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public DownloadManifest readManifest() throws IOException {

        Path path = Path.of(manifestPath);

        if (!Files.exists(path)) {
            throw new IOException(
                    "Download manifest not found: " + path.toAbsolutePath()
            );
        }

        if (!Files.isRegularFile(path)) {
            throw new IOException(
                    "Manifest path is not a file: " + path.toAbsolutePath()
            );
        }

        return objectMapper.readValue(path.toFile(), DownloadManifest.class);
    }
}
