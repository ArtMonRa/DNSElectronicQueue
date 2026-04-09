package com.artmonra.dns.dnselectronicqueue.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ResourceManager {
    private static final String RESOURCES_DIR = "resources";

    private Path resourceDir;

    public ResourceManager(Path rootDir) {
        resourceDir = rootDir.resolve(RESOURCES_DIR);
        try {
            Files.createDirectories(resourceDir);
        } catch (IOException e) {
            throw new RuntimeException("Don't create resource directory: ", e);
        }
    }

    public Path getResourcePath() {
        return this.resourceDir;
    }
}
