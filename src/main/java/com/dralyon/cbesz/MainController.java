package com.dralyon.cbesz;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class MainController {

    // 1. Enlazamos los elementos de tu interfaz
    @FXML
    public TextField jsonPath;

    @FXML
    public TextArea jsonTextAreaContent;

    // 2. Aquí guardamos el JSON en memoria para usarlo después
    public JsonNode loadedJson;

    // 3. Este es el método que se ejecutará al pulsar el botón "Load"
    @FXML
    public void loadJson(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Seleccionar archivo JSON");

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Archivos JSON", "*.json")
        );

        File selectedFile = fileChooser.showOpenDialog(jsonPath.getScene().getWindow());

        if (selectedFile != null) {
            try {
                // Escribe la ruta en tu TextField
                jsonPath.setText(selectedFile.getAbsolutePath());

                // Lee el archivo completo

                String content = "";
                try {
                    // Intento 1: UTF-8 (Estándar web)
                    content = Files.readString(selectedFile.toPath(), StandardCharsets.UTF_8);
                } catch (java.nio.charset.MalformedInputException e1) {
                    try {
                        // Intento 2: UTF-16 (El formato por defecto que usa Unreal Engine al exportar texto)
                        content = Files.readString(selectedFile.toPath(), StandardCharsets.UTF_16);
                    } catch (java.nio.charset.MalformedInputException e2) {
                        try {
                            // Intento 3: Shift-JIS (Codificación nativa japonesa de Windows)
                            content = Files.readString(selectedFile.toPath(), java.nio.charset.Charset.forName("Shift_JIS"));
                        } catch (Exception e3) {
                            // Si todo falla, usa la codificación de tu sistema
                            content = Files.readString(selectedFile.toPath(), java.nio.charset.Charset.defaultCharset());
                        }
                    }
                }

                // Lo muestra en tu TextArea grande
                jsonTextAreaContent.setText(content);

                // Lo transforma y lo guarda en tu variable usando Jackson
                ObjectMapper mapper = new ObjectMapper();
                loadedJson = mapper.readTree(content);

                System.out.println("JSON loaded correctly. It has " + loadedJson.size() + " main nodes.");

            } catch (Exception e) {
                jsonTextAreaContent.setText("Error loading file: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    @FXML
    public void goToView2(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("cutscene-editor-view.fxml"));
            Parent view2Root = loader.load();

            SceneCutEditorController view2Controller = loader.getController();

            // 1. Extraemos el Nodo (Botón) que disparó el evento y su Escena
            Node botonPulsado = (Node) event.getSource();
            Scene currentMainScene = botonPulsado.getScene();

            // 2. Extraemos el ID del botón ("opening", "normalWin", etc.)
            String buttonId = botonPulsado.getId();

            // 3. Pasamos todo a la nueva vista
            view2Controller.initData(this, currentMainScene, buttonId);

            Stage stage = (Stage) currentMainScene.getWindow();
            stage.setScene(new Scene(view2Root));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}