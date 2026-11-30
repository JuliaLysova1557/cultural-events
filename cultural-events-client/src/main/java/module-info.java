/** Настольный JavaFX-клиент информационно-справочной системы культурных мероприятий. */
open module ru.fa.culturalevents.client {
    requires java.net.http;
    requires static jdk.httpserver;
    requires javafx.controls;
    requires javafx.fxml;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jsr310;

    exports ru.fa.culturalevents.client;
}
