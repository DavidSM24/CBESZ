package com.dralyon.cbesz;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class MainApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(MainApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1275, 695);
        // --- NUEVO: CARGAR EL CSS GLOBALMENTE ---
        String css = getClass().getResource("dark-theme.css").toExternalForm();
        scene.getStylesheets().add(css);

        stage.setTitle("Cutscene Editor");
        stage.setScene(scene);
        stage.show();
    }
}
