package com.artmonra.dns.dnselectronicqueue.io;

import com.artmonra.dns.dnselectronicqueue.system.windows.WindowsEnvironment;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public class AppDirectoriesManager {

    private final Path appRootDir;
    private final Path edgeUserDataDir;
    private final Path configsDir;
    private final Path resourcesDir;

    public AppDirectoriesManager() throws IOException {

        Path appDataDir = resolveAppDataDir();

        appRootDir = appDataDir.resolve(AppDirectories.ROOT_DIR_NAME);
        edgeUserDataDir = appRootDir.resolve(AppDirectories.EDGE_USER_DATA_DIR_NAME);
        configsDir = appRootDir.resolve(AppDirectories.CONFIG_DIR_NAME);
        resourcesDir = appRootDir.resolve(AppDirectories.RESOURCES_DIR_NAME);

        initDirectories();
    }

    private Path resolveAppDataDir() throws IOException {

        try {
            String v = WindowsEnvironment.getAppDataDir();
            if (v == null || v.isBlank())
                throw new IOException("Переменная окружения APPDATA отсутствует или пуста.");

            Path path = Path.of(v).normalize();

            if (!path.isAbsolute())
                throw new IOException("APPDATA не содержит абсолютный путь: " + v);

            return path;
        } catch (InvalidPathException | SecurityException e) { throw new IOException(e); }
    }

    private void initDirectories() throws IOException {
        ensureDirectory(appRootDir);
        ensureDirectory(edgeUserDataDir);
        ensureDirectory(configsDir);
        ensureDirectory(resourcesDir);
    }

    private void ensureDirectory(Path directory) throws IOException {
        Files.createDirectories(directory);

        if (!Files.isReadable(directory))
            throw new AccessDeniedException(directory.toString(), null, "Отсутствует доступ на чтение.");
        if (!Files.isWritable(directory))
            throw new AccessDeniedException(directory.toString(), null, "Отсутствует доступ на запись.");
    }

    public Path getAppRootDir() {
        return appRootDir;
    }
    public Path getEdgeUserDataDir() {
        return edgeUserDataDir;
    }
    public Path getConfigsDir() {
        return configsDir;
    }
    public Path getResourcesDir() {
        return resourcesDir;
    }
}
