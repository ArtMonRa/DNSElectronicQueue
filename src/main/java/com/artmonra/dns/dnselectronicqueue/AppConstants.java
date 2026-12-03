package com.artmonra.dns.dnselectronicqueue;

import java.util.List;

public final class AppConstants {

    private AppConstants() {}

    // Основная директория приложения
    public static final String APP_DIR = "EQ-Kiosk";

    /**
     * <b>Имя процесса в системе и записи в реестре.</b>
     * <p>Необходимо для отслеживания в диспетчере, журналах, и используется в качестве наименования ключа в реестре.</p>
     * @since 1.1.8
     */
    private static final String RUN_VALUE_NAME = "AMR-DNS-EQ";
    private static final String RUN_KEY_HKLM = "HKLM\\Software\\Microsoft\\Windows\\CurrentVersion\\Run";

    /**
     * <b>Имя выделенного каталога Microsoft Edge.</b>
     * <p>Изолирует и сохраняет данные браузера между запусками Edge, для сохранения ранее заданных настроек сайта без необходимости повторного ввода.</p>
     * <p>Изменение приведёт к созданию нового каталога с необходимостью повторного ввода настроек, без удаления старого каталога.</p>
     * @since 1.1.0
     */
    public static final String EDGE_USER_DATA_DIR_NAME = "edge-profile";

    // Ключи настроек в файле конфигурации


    // Список адресов ЭО
    public static final List<String> PRESET_URLS = List.of(
            "https://dv-eq.dns-shop.ru/", "https://mow-eq.dns-shop.ru/", "https://ural-eq.dns-shop.ru/"
    );
}
