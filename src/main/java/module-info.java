module com.artmonra.dns.dnselectronicqueue {
    requires javafx.controls;
    requires javafx.fxml;

    requires com.dlsc.formsfx;
    requires org.kordamp.bootstrapfx.core;
    requires javafx.web;
    requires javafx.graphics;

    opens com.artmonra.dns.dnselectronicqueue to javafx.fxml;
    exports com.artmonra.dns.dnselectronicqueue;
}