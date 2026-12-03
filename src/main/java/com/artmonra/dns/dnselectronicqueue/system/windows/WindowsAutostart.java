package com.artmonra.dns.dnselectronicqueue.system.windows;

import com.artmonra.dns.dnselectronicqueue.system.windows.dto.RegistryValue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class WindowsAutostart {

    // Имя значения ключа в реестре
    private static final String VALUE_NAME_RUN = "AMR-DNS-EQ";

    private static final String HKLM_KEY_RUN = "HKLM\\Software\\Microsoft\\Windows\\CurrentVersion\\Run";

    private final WindowsRegistry registry;
    private final ElevatedCommandExecutor executor;

    public WindowsAutostart(WindowsRegistry registry, ElevatedCommandExecutor executor) {
        this.registry = Objects.requireNonNull(registry);
        this.executor = Objects.requireNonNull(executor);
    }

    public boolean isEnabled(Path executablePath) throws IOException, InterruptedException {
        Optional<RegistryValue> value = registry.findValue(HKLM_KEY_RUN, VALUE_NAME_RUN);

        if (value.isEmpty()) return false;

        RegistryValue entry = value.get();

        return entry.type() == RegistryValueType.REG_SZ
                && buildRunValue(executablePath).equalsIgnoreCase(entry.data());
    }

    public List<String> buildEnableCommand(Path executablePath) {
        return registry.buildAddCommand(
                HKLM_KEY_RUN,
                VALUE_NAME_RUN,
                RegistryValueType.REG_SZ,
                buildRunValue(executablePath)
        );
    }

    public void enable(Path executablePath) throws IOException, InterruptedException {
        if (isEnabled(executablePath)) return;

        executor.execute(List.of(buildEnableCommand(executablePath)));

        if (!isEnabled(executablePath))
            throw new IOException("Не удалось подтвердить включение автозапуска.");
    }

    public void disable() throws IOException, InterruptedException {
        if (!hasEntry()) return;

        executor.execute(List.of(buildDisableCommand()));

        if (hasEntry())
            throw new IOException("Не удалось подтвердить отключение автозапуска.");
    }

    public boolean hasEntry() throws IOException, InterruptedException {
        return registry.findValue(HKLM_KEY_RUN, VALUE_NAME_RUN).isPresent();
    }

    public List<String> buildDisableCommand() {
        return registry.buildDeleteCommand(HKLM_KEY_RUN, VALUE_NAME_RUN);
    }

    private String buildRunValue(Path executablePath) {
        return "\"" + executablePath.toAbsolutePath().normalize() + "\"";
    }

}
