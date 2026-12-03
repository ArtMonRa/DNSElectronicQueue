package com.artmonra.dns.dnselectronicqueue.io.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class ConfigManager {
    private static final String CONFIGS_DIR = "configs";
    private static final String APP_CONFIG_FILE_NAME = "config.amrp";

    private final Path appConfigPath;

    public ConfigManager(Path rootDir) {
        appConfigPath = createConfigDir(rootDir);
    }

    private Path createConfigDir(Path rootDir) {
        Path dir = Paths.get(rootDir.toAbsolutePath().toString(), CONFIGS_DIR);
        try {
            Files.createDirectories(dir);
            return dir.resolve(APP_CONFIG_FILE_NAME);
        } catch (IOException e) {
            throw new RuntimeException("Can't create config file: ", e);
        }
    }

    public Path getConfigPath() {
        return this.appConfigPath;
    }

    public Properties loadOrEmpty() {
        Properties p = new Properties();
        if (Files.exists(appConfigPath)) {
            try (InputStream in = Files.newInputStream(appConfigPath)) {
                p.load(in);
            } catch (IOException ignored) {}
        }
        return p;
    }

    public boolean save(Properties props) {
        try (OutputStream out = Files.newOutputStream(appConfigPath)) {
            props.store(out, "EQ-Kiosk config");
            return true;
        } catch (IOException e) {
            System.err.println("Can't save data to config: " + e.getMessage());
            return false;
        }
    }

}
