package com.artmonra.dns.dnselectronicqueue.system.windows;

import java.nio.file.Path;
import java.util.Locale;

public final class WindowsEnvironment {

    private static final String APP_DATA_ENV_KEY = "APPDATA";

    private static final String JPACKAGE_APP_PATH_KEY = "jpackage.app-path";

    private WindowsEnvironment() {}

    public static String getAppDataDir() {
        return System.getenv(APP_DATA_ENV_KEY);
    }

    /* Поиск пути исполняемого файла. Не гарант, надо думать над решением если будут ошибки. */
    public static Path resolveExecutablePath() {
        // Приложение собранное через jpackage имеет ключ jpackage.app-path со значением пути (не всегда)
        String packagedPath = System.getProperty(JPACKAGE_APP_PATH_KEY);

        if (packagedPath != null && !packagedPath.isBlank())
            return Path.of(packagedPath);

        // Поиск через текущий процесс (низкий шанс и возможны ошибки)
        return ProcessHandle.current()
                .info()
                .command()
                .map(Path::of)
                .orElseThrow(() -> new IllegalStateException("Не удалось определить путь к исполняемому файлу."));
    }

    public static boolean isPackagedExecutable() {
        // В связи с необходимостью запускать через IDEA (java.exe) делаю проверку исполняемого файла
        String fileName = resolveExecutablePath().getFileName()
                .toString().toLowerCase(Locale.ROOT);

        return fileName.endsWith(".exe")
                && !fileName.equals("java.exe") && !fileName.equals("javaw.exe");
    }
}
