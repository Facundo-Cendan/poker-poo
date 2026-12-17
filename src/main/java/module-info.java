module ar.edu.unlu.poker {
    requires javafx.controls;
    requires javafx.fxml;
    requires LibreriaRMIMVC;
    requires java.rmi;
    requires javafx.media;
    requires java.desktop;

    exports ar.edu.unlu.poker;
    exports modelo;
    exports enums;
    exports controlador;
    exports vista;
    exports serializacion;

    opens vista to javafx.fxml;
    opens modelo;
}