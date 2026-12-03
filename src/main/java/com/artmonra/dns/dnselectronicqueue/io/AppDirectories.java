package com.artmonra.dns.dnselectronicqueue.io;

public final class AppDirectories {

    private AppDirectories() {}

    // Основная директория приложения
    static final String ROOT_DIR_NAME = "EQ-Kiosk";
    /**
     * <b>Имя выделенного каталога Microsoft Edge.</b>
     * <p>Изолирует и сохраняет данные браузера между запусками Edge, для сохранения ранее заданных настроек сайта без необходимости повторного ввода.</p>
     * <p>Изменение приведёт к созданию нового каталога с необходимостью повторного ввода настроек, без удаления старого каталога.</p>
     * @since 1.1.0
     */
    static final String EDGE_USER_DATA_DIR_NAME = "edge-profile";
    static final String CONFIG_DIR_NAME = "configs";
    static final String RESOURCES_DIR_NAME = "resources";
}
