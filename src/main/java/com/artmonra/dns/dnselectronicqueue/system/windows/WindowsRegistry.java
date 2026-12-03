package com.artmonra.dns.dnselectronicqueue.system.windows;

import com.artmonra.dns.dnselectronicqueue.system.windows.dto.RegistryValue;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WindowsRegistry {
    private static final String REG_EXECUTABLE = "reg.exe";

    private static final long QUERY_TIMEOUT_SECONDS = 5;

    private final Charset outputCharset;

    public WindowsRegistry() {
        this(Charset.defaultCharset());
    }

    public WindowsRegistry(Charset outputCharset) {
        this.outputCharset = Objects.requireNonNull(outputCharset);
    }

    public Optional<RegistryValue> findValue(String keyPath, String valueName) throws IOException, InterruptedException{
        String output = executeQuery(List.of(
                REG_EXECUTABLE,
                "query",
                keyPath
        ));

        return findParsedValue(output, valueName);
    }

    private Optional<RegistryValue> findParsedValue(String output, String valueName) throws IOException {
        Pattern p = Pattern.compile(
                "^[ \\t]*"
                        + Pattern.quote(valueName)
                        + "[ \\t]+(REG_[A-Z0-9_]+)"
                        + "(?:[ \\t]+(.*))?$",
                Pattern.MULTILINE | Pattern.CASE_INSENSITIVE
        );

        Matcher m = p.matcher(output);
        if (!m.find()) return Optional.empty();

        try {
            RegistryValueType type = RegistryValueType.valueOf(m.group(1).toUpperCase(Locale.ROOT));

            String data = m.group(2);

            return Optional.of(
                    new RegistryValue(
                            valueName,
                            type,
                            data == null ? "" : data
                    )
            );
        } catch (IllegalArgumentException e) {
            throw new IOException("Неподдерживаемый тип значения реестра", e);
        }
    }

    public RegistryValue query(String keyPath, String valueName) throws IOException, InterruptedException {
        String output = executeQuery(List.of(
                REG_EXECUTABLE,
                "query",
                keyPath,
                "/v",
                valueName
        ));

        return findParsedValue(output, valueName)
                .orElseThrow(() -> new IOException("Не удалось распознать значение реестра: " + valueName));
    }

    private String executeQuery(List<String> command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command)
                .redirectErrorStream(true).start();

        FutureTask<byte[]> outputTask = new FutureTask<>(() -> {
            try (var input = process.getInputStream()) {
                return input.readAllBytes();
            }
        });

        Thread.ofVirtual().start(outputTask);

        try {
            if (!process.waitFor(QUERY_TIMEOUT_SECONDS, TimeUnit.SECONDS))
                throw new IOException("Превышено время выполнения команды реестра.");

            String output = new String(outputTask.get(1, TimeUnit.SECONDS), outputCharset);

            int exitCode = process.exitValue();

            if (exitCode != 0)
                throw new IOException("Ошибка чтения реестра. Код: " + exitCode + "\n" + output);

            return output;

        } catch (ExecutionException e) {
            throw new IOException("Ошибка чтения вывода процесса.", e.getCause());

        } catch (TimeoutException e) {
            throw new IOException("Превышено время ожидания вывода процесса.", e);

        } finally {
            if (process.isAlive()) process.destroyForcibly();
            if (outputTask.isDone()) outputTask.cancel(true);
        }
    }

    /* Команда внесения/создания/изменения */
    public List<String> buildAddCommand(String keyPath, String valueName, RegistryValueType type, String data) {
        return List.of(
                REG_EXECUTABLE,
                "add",
                keyPath,
                "/v", valueName,
                "/t", type.name(),
                "/d", data,
                "/f"
        );
    }

    /* Команда удаления */
    public List<String> buildDeleteCommand(String keyPath, String valueName) {
        return List.of(
                REG_EXECUTABLE,
                "delete",
                keyPath,
                "/v", valueName,
                "/f"
        );
    }
}
