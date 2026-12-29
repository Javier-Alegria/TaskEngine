module com.taskengine.taskengine {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.rmi;
    requires java.sql;


    opens com.taskengine.taskengine to javafx.fxml;
    exports com.taskengine.taskengine;
}