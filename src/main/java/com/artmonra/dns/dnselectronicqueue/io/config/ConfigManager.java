package com.artmonra.dns.dnselectronicqueue.io.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.util.Objects;
import java.util.Properties;

public class ConfigManager {
    private static final String APP_CONFIG_FILE_NAME = "config.amrp";

    private final Path appConfigPath;

    public ConfigManager(Path configsDir) {
        // Сразу проверяем npe
        Objects.requireNonNull(configsDir, "configsDir");

        this.appConfigPath = configsDir.resolve(APP_CONFIG_FILE_NAME);
    }

    public Path getConfigPath() {
        return this.appConfigPath;
    }

    public Properties loadOrEmpty() throws IOException {
        Properties props = new Properties();

        // Чтение файла с обработкой причины ошибки.
        try (InputStream in = Files.newInputStream(appConfigPath)) { props.load(in); }
        catch (NoSuchFileException e) { return new Properties(); }
        catch (IllegalArgumentException e) {
            throw new IOException("Некорректный формат файла конфигурации: " + appConfigPath, e);
        }

        return props;
    }

    public void save(Properties props) throws IOException {
        // В связи с особенностью java надежнее сделать временный файл конфигурации во избежание потери данных
        Path tempFile = Files.createTempFile(appConfigPath.getParent(), "config-", ".tmp");

        try {
            // Записываем конфигурацию во временный файл
            try (OutputStream out = Files.newOutputStream(tempFile)) {
                props.store(out, "EQ-Kiosk config");
            }

            // Атомарная замена файла конфигурации
            Files.move(
                    tempFile,
                    appConfigPath,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
            );
        } finally { Files.deleteIfExists(tempFile); }
    }

    public Path getAppConfigPath() {
        return this.appConfigPath;
    }
}
