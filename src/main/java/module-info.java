module com.micro.tomasulo {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.fasterxml.jackson.databind;


    opens com.micro.tomasulo to javafx.fxml;
    exports com.micro.tomasulo;
}