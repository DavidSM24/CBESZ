package com.dralyon.cbesz;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

public class MainController {

    // --- VARIABLES DE BÚSQUEDA ---
    @FXML
    public TextField searchField;
    @FXML
    public Label searchCountLabel;

    private java.util.List<Integer> searchResults = new java.util.ArrayList<>();
    private int currentSearchIndex = -1;

    @FXML
    public javafx.scene.layout.FlowPane containerTable1;
    @FXML
    public javafx.scene.layout.FlowPane containerTable2;
    @FXML
    public javafx.scene.layout.FlowPane containerTable3;

    @FXML
    public TextField jsonPath;

    @FXML
    public TextArea jsonTextAreaContent;

    // 2. Aquí guardamos el JSON en memoria para usarlo después
    public JsonNode loadedJson;

    @FXML
    public void initialize() {
        // 1. Listener para el campo de búsqueda (MUEVE EL CURSOR)
        if (searchField != null) {
            searchField.textProperty().addListener((observable, oldValue, newValue) -> {
                realizarBusqueda(newValue, true);
            });
        }

        // 2. NUEVO: Listener para el TextArea (ACTUALIZA EN SILENCIO)
        if (jsonTextAreaContent != null) {
            jsonTextAreaContent.textProperty().addListener((observable, oldValue, newValue) -> {
                // Si el usuario está editando a mano y hay algo en el buscador, actualizamos la cuenta
                String textoBusqueda = searchField.getText();
                if (textoBusqueda != null && !textoBusqueda.isEmpty()) {
                    realizarBusqueda(textoBusqueda, false);
                } else {
                    searchCountLabel.setText("0 of 0");
                }
            });
        }
    }

    // Calcula dónde están todas las coincidencias
    private void realizarBusqueda(String texto, boolean moverCursor) {
        searchResults.clear();
        currentSearchIndex = -1;

        String contenido = jsonTextAreaContent.getText();

        // Si el buscador está vacío o no hay JSON, reseteamos el contador
        if (texto == null || texto.isEmpty() || contenido == null || contenido.isEmpty()) {
            searchCountLabel.setText("0 of 0");
            if (moverCursor) {
                jsonTextAreaContent.deselect(); // Quitamos la selección visual
            }
            return;
        }

        // Convertimos a minúsculas para que la búsqueda ignore mayúsculas/minúsculas
        String contenidoMinusculas = contenido.toLowerCase();
        String target = texto.toLowerCase();

        int index = contenidoMinusculas.indexOf(target);
        while (index >= 0) {
            searchResults.add(index);
            // Seguimos buscando a partir del final de la última palabra encontrada
            index = contenidoMinusculas.indexOf(target, index + target.length());
        }

        // Si hemos encontrado resultados, preparamos el contador
        if (!searchResults.isEmpty()) {
            currentSearchIndex = 0;
            // Si es una búsqueda silenciosa (escribiendo en el textArea), solo actualizamos el Label
            if (!moverCursor) {
                searchCountLabel.setText("1 of " + searchResults.size());
            } else {
                // Si es una búsqueda activa (escribiendo en el buscador), movemos la pantalla
                resaltarResultadoActual();
            }
        } else {
            searchCountLabel.setText("0 of 0");
            if (moverCursor) {
                jsonTextAreaContent.deselect();
            }
        }
    }

    // Navegación: Botón Abajo
    @FXML
    public void searchNext(ActionEvent event) {
        if (searchResults.isEmpty()) return;

        // Sumamos 1. Si llegamos al final, volvemos al principio usando el módulo (%)
        currentSearchIndex = (currentSearchIndex + 1) % searchResults.size();
        resaltarResultadoActual();
    }

    // Navegación: Botón Arriba
    @FXML
    public void searchPrev(ActionEvent event) {
        if (searchResults.isEmpty()) return;

        // Restamos 1. Si estamos en el principio, saltamos al final
        currentSearchIndex = (currentSearchIndex - 1 + searchResults.size()) % searchResults.size();
        resaltarResultadoActual();
    }

    // Aplica el resaltado en el TextArea y actualiza el contador "X of Y"
    private void resaltarResultadoActual() {
        if (searchResults.isEmpty() || currentSearchIndex < 0) return;

        int startIndex = searchResults.get(currentSearchIndex);
        int length = searchField.getText().length();

        // selectRange resalta el texto y mueve el scroll automáticamente hacia él
        jsonTextAreaContent.selectRange(startIndex, startIndex + length);

        // Actualizamos el Label (sumamos 1 porque los arrays empiezan en 0)
        searchCountLabel.setText((currentSearchIndex + 1) + " of " + searchResults.size());
    }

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

                generarBotonesDinamicos();

            } catch (Exception e) {
                jsonTextAreaContent.setText("Error loading file: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    @FXML
    public void goToView2(ActionEvent event) {
        // --- 1. VALIDACIÓN DEL JSON DEL TEXTAREA ---
        String textoModificado = jsonTextAreaContent.getText();

        // Evitamos intentar validar si está vacío (por si pulsaron el botón sin cargar nada)
        if (textoModificado != null && !textoModificado.trim().isEmpty()) {
            try {
                ObjectMapper mapper = new ObjectMapper();
                // Intentamos convertir el texto a JSON
                JsonNode nuevoJson = mapper.readTree(textoModificado);

                // Si no hay errores de sintaxis, actualizamos la variable en memoria
                loadedJson = nuevoJson;

            } catch (Exception jsonError) {
                // Si falla (falta una coma, mal formato, etc.), mostramos la alerta
                javafx.scene.control.Alert alerta = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
                alerta.setTitle("Error de formato JSON");
                alerta.setHeaderText("El JSON introducido manualmente no es válido.");
                alerta.setContentText("Parece que hay un error de sintaxis (quizás falte una coma, o una llave de cierre).\n\n¿Quieres descartar los cambios manuales y recuperar el último JSON válido?");

                java.util.Optional<javafx.scene.control.ButtonType> resultado = alerta.showAndWait();

                if (resultado.isPresent() && resultado.get() == javafx.scene.control.ButtonType.OK) {
                    // El usuario decide recuperar: restauramos el TextArea usando el JSON en memoria
                    if (loadedJson != null) {
                        jsonTextAreaContent.setText(loadedJson.toPrettyString());
                    }
                }

                // Cortamos la ejecución aquí. No vamos a la Vista 2 porque el JSON estaba roto
                return;
            }
        }

        // --- 2. TRANSICIÓN A LA VISTA 2 (Tu código original) ---
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("cutscene-editor-view.fxml"));
            Parent view2Root = loader.load();

            SceneCutEditorController view2Controller = loader.getController();

            // Extraemos el Nodo (Botón) que disparó el evento y su Escena
            Node botonPulsado = (Node) event.getSource();
            Scene currentMainScene = botonPulsado.getScene();

            // Extraemos el ID del botón ("opening", "table1_condition3_item2", etc.)
            String buttonId = botonPulsado.getId();

            // Pasamos todo a la nueva vista
            view2Controller.initData(this, currentMainScene, buttonId);

            Scene view2Scene = new Scene(view2Root);
            view2Scene.getStylesheets().add(getClass().getResource("dark-theme.css").toExternalForm());
            Stage stage = (Stage) currentMainScene.getWindow();
            stage.setScene(view2Scene);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Método que clasifica y genera los botones
    private void generarBotonesDinamicos() {
        // 1. Limpiamos los contenedores
        containerTable1.getChildren().clear();
        containerTable2.getChildren().clear();
        containerTable3.getChildren().clear();

        JsonNode cutscenesNode = loadedJson.path("cutscenesDataAsset");

        if (cutscenesNode.isObject()) {
            java.util.Iterator<String> fieldNames = cutscenesNode.fieldNames();

            // 2. Mapas para agrupar: Map<NombreDelGrupo, ListaDeIDs>
            Map<String, List<String>> table1Groups = new java.util.LinkedHashMap<>();
            Map<String, List<String>> table2Groups = new java.util.LinkedHashMap<>();
            Map<String, List<String>> table3Groups = new java.util.LinkedHashMap<>();

            // 3. Clasificamos cada elemento
            while (fieldNames.hasNext()) {
                String key = fieldNames.next();

                if (key.startsWith("table1_")) {
                    agruparClave(key, table1Groups, "table1_");
                } else if (key.startsWith("table2_")) {
                    agruparClave(key, table2Groups, "table2_");
                } else if (key.startsWith("table3_")) {
                    agruparClave(key, table3Groups, "table3_");
                }
            }

            // 4. Dibujamos las tarjetas (columnas) en la interfaz
            dibujarGrupos(table1Groups, containerTable1);
            dibujarGrupos(table2Groups, containerTable2);
            dibujarGrupos(table3Groups, containerTable3);
        }
    }

    // Clasifica el JSON ID en grupos como "Condition 3" o "Special Events"
    private void agruparClave(String fullKey, Map<String, List<String>> map, String prefix) {
        String rawName = fullKey.substring(prefix.length());
        String groupName = "Other";

        if (rawName.startsWith("condition")) {
            // Ejemplo: condition3_item2 -> extrae el "3"
            String[] parts = rawName.split("_");
            if (parts.length > 0) {
                String num = parts[0].replace("condition", "");
                groupName = "Condition " + num;
            }
        } else if (rawName.startsWith("sp_")) {
            groupName = "Special Conditions";
        }

        // Si el grupo no existe lo crea, y añadimos la clave
        map.putIfAbsent(groupName, new java.util.ArrayList<>());
        map.get(groupName).add(fullKey);
    }

    // Genera el botón y limpia su texto visual sin perder su ID funcional
    private Button crearBotonDinamico(String id) {
        String labelTexto = id;

        // Limpiamos el texto que lee el usuario
        if(id.contains("_item")) {
            labelTexto = "Item " + id.substring(id.lastIndexOf("item") + 4);
        } else if (id.endsWith("sp_win")) {
            labelTexto = "SP Win";
        } else if (id.endsWith("sp_lose")) {
            labelTexto = "SP Lose";
        }

        Button btn = new Button(labelTexto);
        btn.setId(id); // EL ID SE MANTIENE INTACTO PARA TU MÉTODO goToView2

        btn.setPrefHeight(30);
        btn.setMaxWidth(Double.MAX_VALUE); // Fuerza al botón a ocupar todo el ancho disponible en su tarjeta

        btn.setOnAction(this::goToView2);

        return btn;
    }

    // Crea visualmente las tarjetas y mete los botones verticales dentro
    private void dibujarGrupos(Map<String, List<String>> mapGrupos, javafx.scene.layout.FlowPane contenedor) {
        for (Map.Entry<String, List<String>> entry : mapGrupos.entrySet()) {
            String titulo = entry.getKey();
            List<String> claves = entry.getValue();

            // Crear la tarjeta (VBox)
            VBox tarjeta = new VBox(10); // 10px de separación entre los botones
            tarjeta.setPrefWidth(220);   // Ancho fijo para que todas las columnas midan igual
            tarjeta.setStyle(
                    "-fx-background-color: #ffffff; " +
                            "-fx-border-color: #d0d0d0; " +
                            "-fx-border-width: 1px; " +
                            "-fx-border-radius: 8px; " +
                            "-fx-background-radius: 8px; " +
                            "-fx-padding: 15px; " +
                            "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.08), 5, 0, 0, 2);"
            );

            // Crear el título
            Label lblTitulo = new Label(titulo);
            lblTitulo.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #333333;");
            tarjeta.getChildren().add(lblTitulo);

            // Añadir un separador de línea entre el título y los botones
            tarjeta.getChildren().add(new Separator());

            // Generar y añadir los botones
            for (String key : claves) {
                Button btn = crearBotonDinamico(key);
                tarjeta.getChildren().add(btn);
            }

            // Añadir la tarjeta completa al contenedor principal
            contenedor.getChildren().add(tarjeta);
        }
    }

    @FXML
    public void saveJson(ActionEvent event) {
        // 1. Comprobamos que haya algo en memoria para guardar
        if (loadedJson == null) {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.WARNING);
            alert.setTitle("Aviso");
            alert.setHeaderText("No hay datos");
            alert.setContentText("No hay ningún archivo JSON cargado en memoria para guardar.");
            alert.showAndWait();
            return; // Cortamos la ejecución
        }

        // 2. Instanciamos el FileChooser
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Guardar archivo JSON");

        // Le añadimos un filtro para que obligue a guardarlo como .json
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Archivos JSON (*.json)", "*.json")
        );

        // 3. Mostramos la ventana de "Guardar como..."
        // Obtenemos la ventana actual usando el textField jsonPath que ya tienes enlazado
        File fileToSave = fileChooser.showSaveDialog(jsonPath.getScene().getWindow());

        if (fileToSave != null) {
            try {
                // Extra de seguridad: Si el usuario borra la extensión al escribir el nombre, se la ponemos
                if (!fileToSave.getName().toLowerCase().endsWith(".json")) {
                    fileToSave = new File(fileToSave.getParentFile(), fileToSave.getName() + ".json");
                }

                // 4. Usamos Jackson para escribir el archivo en el disco
                ObjectMapper mapper = new ObjectMapper();

                // writerWithDefaultPrettyPrinter() se asegura de que el JSON no quede
                // en una sola línea ilegible, sino tabulado y estructurado
                mapper.writerWithDefaultPrettyPrinter().writeValue(fileToSave, loadedJson);

                // Mostramos confirmación de éxito
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
                alert.setTitle("Guardado Exitoso");
                alert.setHeaderText(null);
                alert.setContentText("El archivo se ha guardado correctamente en:\n" + fileToSave.getAbsolutePath());
                alert.showAndWait();

            } catch (Exception e) {
                // Si falla por permisos de administrador, disco lleno, etc.
                e.printStackTrace();
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Error");
                alert.setHeaderText("No se pudo guardar el archivo");
                alert.setContentText(e.getMessage());
                alert.showAndWait();
            }
        }
    }

    @FXML
    public void resetJson(ActionEvent event) {
        // 1. Comprobamos que haya algo en memoria para restaurar
        if (loadedJson == null) {
            return; // Si no hay JSON cargado, el botón no hace nada
        }

        // 2. Mostramos una alerta de confirmación por seguridad
        javafx.scene.control.Alert alerta = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION);
        alerta.setTitle("Confirmar Reset");
        alerta.setHeaderText("Vas a descartar las ediciones manuales");
        alerta.setContentText("¿Estás seguro de que quieres sobreescribir el texto con el último estado válido guardado en memoria? Perderás los cambios manuales que no hayan sido procesados.");

        java.util.Optional<javafx.scene.control.ButtonType> resultado = alerta.showAndWait();

        // 3. Si el usuario pulsa "Aceptar", restauramos el texto
        if (resultado.isPresent() && resultado.get() == javafx.scene.control.ButtonType.OK) {
            jsonTextAreaContent.setText(loadedJson.toPrettyString());
        }
    }
}