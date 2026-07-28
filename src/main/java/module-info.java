module com.dralyon.cbesz {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.fasterxml.jackson.databind;

    opens com.dralyon.cbesz to javafx.fxml;
    exports com.dralyon.cbesz;
}