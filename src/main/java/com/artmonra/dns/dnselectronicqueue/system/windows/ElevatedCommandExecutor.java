package com.artmonra.dns.dnselectronicqueue.system.windows;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public final class ElevatedCommandExecutor {

    private static final String POWERSHELL_EXECUTABLE = "powershell.exe";

    public void execute(List<List<String>> commands) throws IOException, InterruptedException {
        Objects.requireNonNull(commands, "commands");

        if (commands.isEmpty()) return;

        String script = buildScript(commands);
        String encodedScript = encodeScript(script);

        String launcher = buildLauncher(encodedScript);

        Process process = new ProcessBuilder(
                POWERSHELL_EXECUTABLE,
                "-NoProfile",
                "-NonInteractive",
                "-EncodedCommand",
                encodeScript(launcher)
        ).inheritIO().start();

        int exitCode = process.waitFor();

        if (exitCode != 0)
            throw new IOException("Ошибка выполнения административных команд.\nКод завершения: " + exitCode);
    }

    private String buildLauncher(String encodedScript) {
        return """
                $ErrorActionPreference = 'Stop'
                
                try {
                    $process = Start-Process `
                        -FilePath "$PSHOME\\powershell.exe" `
                        -Verb RunAs `
                        -ArgumentList '-NoProfile -NonInteractive -EncodedCommand %s' `
                        -PassThru `
                        -Wait
                    exit $process.ExitCode
                } catch {
                    [Console]::Error.WriteLine($_.Exception.Message)
                    exit 1
                }
                """.formatted(encodedScript);
    }

    private String buildScript(List<List<String>> commands) {
        StringBuilder script = new StringBuilder();
        script.append("""
                $ErrorActionPreference = 'Stop'
                
                try {
                """);

        for (List<String> command : commands) {
            if (command == null || command.isEmpty())
                throw new IllegalArgumentException("Команда не может быть пустой.");

            String executable = command.getFirst();

            String args = command.stream()
                    .skip(1)
                    .map(this::quoteWindowsArgument)
                    .collect(Collectors.joining(" "));

            script.append("""
                    $info = New-Object System.Diagnostics.ProcessStartInfo
                    $info.FileName = %s
                    $info.Arguments = %s
                    $info.UseShellExecute = $false
                    
                    $process = [System.Diagnostics.Process]::Start($info)
                    $process.WaitForExit()
                    
                    if ($process.ExitCode -ne 0) {
                        exit $process.ExitCode
                    }
                    """.formatted(quotePowerShellString(executable), quotePowerShellString(args))
            );
        }

        script.append("""
                } catch {
                    [Console]::Error.WriteLine($_.Exception.Message)
                    exit 1
                }
                
                exit 0
                """);

        return script.toString();
    }

    private String encodeScript(String script) {
        return Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
    }

    private String quotePowerShellString(String value) {
        return "'" + value.replace("'","''") + "'";
    }

    private String quoteWindowsArgument(String argument) {
        StringBuilder result = new StringBuilder("\"");
        int backslashes = 0;

        for (char c : argument.toCharArray()) {
            if (c == '\\') {
                backslashes++;
                continue;
            }

            if (c == '"')
                result.append("\\".repeat(backslashes * 2 + 1));
            else
                result.append("\\".repeat(backslashes));
            result.append(c);
            backslashes = 0;
        }

        result.append("\\".repeat(backslashes * 2));
        result.append('"');

        return result.toString();
    }
}
