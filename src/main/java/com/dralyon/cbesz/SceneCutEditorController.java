package com.dralyon.cbesz;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.fxml.FXML;
import javafx.geometry.HPos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class SceneCutEditorController
{
    @FXML
    private Button return_button;
    @FXML
    private Label event_title_label;
    @FXML
    private ListView<String> listCutscenes;
    @FXML
    private VBox subtitlesContainer; // El nuevo contenedor

    @FXML
    private TextField pictureTextField; // Vinculado a la pestaña Image

    private ObjectNode currentSceneNode = null; // Guarda toda la escena actual
    private boolean isLoadingScene = false; // Evita que el listener salte solo por cambiar de escena

    // Controller Variables
    private MainController mainController;
    private Scene mainScene;
    private String scenecutReference; // cutscene id, example opening

    // Json Variables

    JsonNode json = null;
    JsonNode cutScenesNode = null;

    // Actual Selection Variables
    JsonNode selectedCESubtitlesNode = null;


    public void initData(MainController mainController, Scene mainScene, String scenecutReference) {
        this.mainController = mainController;
        this.mainScene = mainScene;
        this.scenecutReference = scenecutReference;

        this.event_title_label.setText(scenecutReference);

        json = mainController.loadedJson;

        // 1. get cutscenes array from parent node depending on cutSceneReference
        cutScenesNode = json.path("cutscenesDataAsset").path(scenecutReference).path("cutScenes");

        // 2. Instantiate escene list
        listCutscenes.getItems().clear();
        if (cutScenesNode.isArray()) {
            int totalEscenas = cutScenesNode.size();
            for (int i = 0; i < totalEscenas; i++) {
                // Añade "CE 1", "CE 2", "CE 3"... al ListView
                listCutscenes.getItems().add("Scene " + (i + 1));
            }
        }

        // 3. AÑADIMOS EL LISTENER AL LISTVIEW
        listCutscenes.getSelectionModel().selectedIndexProperty().addListener((observable, oldValue, newValue) -> {
            // Comprobamos que el índice sea válido (>= 0).
            // Esto es crucial porque cuando haces listCutscenes.getItems().clear(),
            // el índice seleccionado pasa a ser -1, y sin esta comprobación daría error.
            if (newValue != null && newValue.intValue() >= 0) {
                loadScene(newValue.intValue());
            }
        });

        // NUEVO: Añadimos el listener para el TextField de la imagen
        pictureTextField.textProperty().addListener((observable, oldValue, newValue) -> {
            // Solo actualizamos el JSON si NO estamos en medio de un cambio de escena
            if (!isLoadingScene && currentSceneNode != null) {
                JsonNode picNode = currentSceneNode.path("picture");

                // Si el nodo "picture" no existe (por si el JSON viene incompleto), lo creamos
                if (picNode.isMissingNode() || !picNode.isObject()) {
                    picNode = currentSceneNode.putObject("picture");
                }

                // --- MODIFICACIÓN: Comprobamos si el campo está vacío ---
                // Si está vacío o solo tiene espacios, guardamos "None". Si no, guardamos lo que haya escrito.
                String valorAGuardar = (newValue == null || newValue.trim().isEmpty()) ? "None" : newValue;

                // Actualizamos la clave en memoria en tiempo real
                ((ObjectNode) picNode).put("key", valorAGuardar);
            }
        });

        // 4. Seleccionamos el primer elemento por defecto en la UI (esto disparará el listener)
        // Sustituimos loadScene(0) directo por la selección en la lista para que quede marcado visualmente.
        if (!listCutscenes.getItems().isEmpty()) {
            listCutscenes.getSelectionModel().select(0);
        }
    }

    public void loadScene(int esceneIndex) {
        isLoadingScene = true; // Bloqueamos el listener de la imagen temporalmente

        // Guardamos la referencia de la escena completa
        currentSceneNode = (ObjectNode) cutScenesNode.get(esceneIndex);
        selectedCESubtitlesNode = currentSceneNode.path("subtitles");

        // --- GESTIÓN DE LA IMAGEN ---
        // Extraemos la key de la imagen de esta escena y la ponemos en el TextField
        String pictureKey = currentSceneNode.path("picture").path("key").asText("None");
        pictureTextField.setText(pictureKey);

        // --- GESTIÓN DE LOS SUBTÍTULOS ---
        // 1. Limpiamos el contenedor visual por si había subtítulos de otra escena
        subtitlesContainer.getChildren().clear();

        // 2. Comprobamos si hay subtítulos y los recorremos
        if (selectedCESubtitlesNode.isArray()) {
            ArrayNode subtitulosArray = (ArrayNode) selectedCESubtitlesNode;

            for (int i = 0; i < subtitulosArray.size(); i++) {
                ObjectNode subtituloActual = (ObjectNode) subtitulosArray.get(i);

                // 3. Llamamos a un método auxiliar que crea la interfaz gráfica
                GridPane bloqueUI = crearBloqueSubtituloVisual(subtituloActual, i);

                // 4. Lo añadimos al contenedor principal
                subtitlesContainer.getChildren().add(bloqueUI);
            }
        }

        isLoadingScene = false; // Desbloqueamos el listener de la imagen
    }

    // Este método construye la UI usando código Java
    private GridPane crearBloqueSubtituloVisual(ObjectNode subtitleNode, int index) {
        GridPane grid = new GridPane();
        grid.setVgap(10);
        grid.setHgap(15);

        grid.setStyle(
                "-fx-background-color: #323232; " +    // Fondo gris oscuro
                        "-fx-border-color: #4b4d4e; " +        // Borde sutil
                        "-fx-border-width: 1px; " +
                        "-fx-border-radius: 8px; " +
                        "-fx-background-radius: 8px; " +
                        "-fx-padding: 15px; " +
                        "-fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.4), 5, 0, 0, 2);" // Sombra un poco más intensa para dar relieve
        );

        grid.setMaxWidth(Double.MAX_VALUE);

        // Configurar columnas
        ColumnConstraints col1 = new ColumnConstraints();
        col1.setHalignment(HPos.RIGHT);
        col1.setPrefWidth(100);
        col1.setMinWidth(100);

        ColumnConstraints col2 = new ColumnConstraints();
        col2.setHgrow(Priority.ALWAYS);
        col2.setMinWidth(10);
        grid.getColumnConstraints().addAll(col1, col2);

        // --- 1. Crear los elementos visuales ---
        Label lblSpeaker = new Label("Speaker");
        Label lblText = new Label("Text");
        Label lblRep1 = new Label("Replacement 1");
        Label lblRep2 = new Label("Replacement 2");

        TextField txtSpeaker = new TextField();
        TextArea txtText = new TextArea();
        txtText.setPrefRowCount(3);
        txtText.setWrapText(true);

        TextField txtRep1 = new TextField();
        TextField txtRep2 = new TextField();

        txtSpeaker.setMinWidth(10);
        txtText.setMinWidth(10);
        txtRep1.setMinWidth(10);
        txtRep2.setMinWidth(10);

        // --- 2. Poblar los elementos con los datos del JSON ---
        txtSpeaker.setText(subtitleNode.path("speakerText").path("key").asText(""));
        txtText.setText(subtitleNode.path("baseText").path("key").asText(""));

        JsonNode replaceWords = subtitleNode.path("replaceWordTexts");
        if (replaceWords.isArray()) {
            if (replaceWords.size() > 0) txtRep1.setText(replaceWords.get(0).path("key").asText(""));
            if (replaceWords.size() > 1) txtRep2.setText(replaceWords.get(1).path("key").asText(""));
        }

        // --- 3. Añadir Listeners para actualizar el JSON en memoria al escribir ---
        txtSpeaker.textProperty().addListener((obs, oldV, newV) -> {
            ((ObjectNode) subtitleNode.path("speakerText")).put("key", newV);
        });

        txtText.textProperty().addListener((obs, oldV, newV) -> {
            ((ObjectNode) subtitleNode.path("baseText")).put("key", newV);
        });

        txtRep1.textProperty().addListener((obs, oldV, newV) -> {
            JsonNode node = subtitleNode.path("replaceWordTexts");
            if (node.isArray()) {
                ArrayNode replaceArray = (ArrayNode) node;

                if (newV.isEmpty()) {
                    if (replaceArray.size() == 1) {
                        replaceArray.remove(0);
                    } else if (replaceArray.size() > 1) {
                        ((ObjectNode) replaceArray.get(0)).put("key", "None");
                    }
                } else {
                    if (replaceArray.size() > 0) {
                        ((ObjectNode) replaceArray.get(0)).put("key", newV);
                    } else {
                        replaceArray.addObject().put("key", newV);
                    }
                }
            }
        });

        txtRep2.textProperty().addListener((obs, oldV, newV) -> {
            JsonNode node = subtitleNode.path("replaceWordTexts");
            if (node.isArray()) {
                ArrayNode replaceArray = (ArrayNode) node;

                if (newV.isEmpty()) {
                    if (replaceArray.size() > 1) {
                        replaceArray.remove(1);
                        if (replaceArray.get(0).path("key").asText().equals("None")) {
                            replaceArray.remove(0);
                        }
                    }
                } else {
                    if (replaceArray.size() > 1) {
                        ((ObjectNode) replaceArray.get(1)).put("key", newV);
                    } else {
                        if (replaceArray.size() == 0) {
                            replaceArray.addObject().put("key", "None");
                        }
                        replaceArray.addObject().put("key", newV);
                    }
                }
            }
        });

        // --- BOTONES DE ACCIÓN (AQUÍ ESTÁ LA MODIFICACIÓN) ---
        Button btnSubir = new Button("↑ Subir");
        Button btnBajar = new Button("↓ Bajar");
        Button btnEliminar = new Button("✖ Eliminar"); // NUEVO BOTÓN

        // Le damos un pequeño toque visual rojo para diferenciarlo
        btnEliminar.setStyle("-fx-text-fill: #d32f2f; -fx-font-weight: bold;");

        btnSubir.setOnAction(e -> {
            ArrayNode arrayNode = (ArrayNode) selectedCESubtitlesNode;
            int currentIndex = subtitlesContainer.getChildren().indexOf(grid);

            if (currentIndex > 0) {
                JsonNode nodeToMove = arrayNode.remove(currentIndex);
                arrayNode.insert(currentIndex - 1, nodeToMove);

                Node visualNode = subtitlesContainer.getChildren().remove(currentIndex);
                subtitlesContainer.getChildren().add(currentIndex - 1, visualNode);

                grid.requestFocus();
            }
        });

        btnBajar.setOnAction(e -> {
            ArrayNode arrayNode = (ArrayNode) selectedCESubtitlesNode;
            int currentIndex = subtitlesContainer.getChildren().indexOf(grid);

            if (currentIndex < subtitlesContainer.getChildren().size() - 1) {
                JsonNode nodeToMove = arrayNode.remove(currentIndex);
                arrayNode.insert(currentIndex + 1, nodeToMove);

                Node visualNode = subtitlesContainer.getChildren().remove(currentIndex);
                subtitlesContainer.getChildren().add(currentIndex + 1, visualNode);

                grid.requestFocus();
            }
        });

        // NUEVA ACCIÓN PARA ELIMINAR CON CONFIRMACIÓN
        btnEliminar.setOnAction(e -> {
            // 1. Creamos la ventana emergente de confirmación
            Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
            confirmacion.setTitle("Confirmar eliminación");
            confirmacion.setHeaderText("Vas a eliminar este diálogo");
            confirmacion.setContentText("¿Estás seguro de que quieres borrarlo? Esta acción no se puede deshacer.");

            // 2. Mostramos la ventana y capturamos qué botón pulsa el usuario
            java.util.Optional<ButtonType> resultado = confirmacion.showAndWait();

            // 3. Comprobamos si ha pulsado "Aceptar" (OK)
            if (resultado.isPresent() && resultado.get() == ButtonType.OK) {

                ArrayNode arrayNode = (ArrayNode) selectedCESubtitlesNode;
                int currentIndex = subtitlesContainer.getChildren().indexOf(grid);

                if (currentIndex >= 0) {
                    // Lo borramos del JSON en memoria
                    arrayNode.remove(currentIndex);

                    // Lo borramos de la pantalla
                    subtitlesContainer.getChildren().remove(currentIndex);
                }
            }
        });

        // Agrupamos los 3 botones en el HBox
        HBox boxBotones = new HBox(10, btnSubir, btnBajar, btnEliminar);

        // --- 4. Añadir los elementos al GridPane (columna, fila) ---
        grid.add(lblSpeaker, 0, 0);
        grid.add(txtSpeaker, 1, 0);

        grid.add(lblText, 0, 1);
        grid.add(txtText, 1, 1);

        grid.add(lblRep1, 0, 2);
        grid.add(txtRep1, 1, 2);

        grid.add(lblRep2, 0, 3);
        grid.add(txtRep2, 1, 3);

        grid.add(boxBotones, 1, 4);

        return grid;
    }

    @FXML
    public void goBackToMain() {
        // 1. Obtenemos el nodo (botón) que disparó el evento
        // 2. A partir de ese nodo, obtenemos la ventana actual (Stage)
        mainController.loadedJson = json;
        mainController.jsonTextAreaContent.setText(json.toPrettyString());
        Stage stage = (Stage) return_button.getScene().getWindow();

        // 3. Le asignamos la escena principal que teníamos guardada en la variable mainScene
        if (mainScene != null) {
            stage.setScene(mainScene);
        }
    }

    @FXML
    public void addNewDialogue(javafx.event.ActionEvent event) {
        // Asegurarnos de que hay una escena seleccionada y el nodo es un array
        if (selectedCESubtitlesNode != null && selectedCESubtitlesNode.isArray()) {
            ArrayNode subtitulosArray = (ArrayNode) selectedCESubtitlesNode;

            // 1. CREAR EL NUEVO NODO JSON
            // addObject() automáticamente crea un "{}" y lo pone al final del array
            ObjectNode newDialogue = subtitulosArray.addObject();

            // Creamos el speakerText
            ObjectNode speakerNode = newDialogue.putObject("speakerText");
            speakerNode.put("key", "none");

            // Creamos el baseText
            ObjectNode textNode = newDialogue.putObject("baseText");
            textNode.put("key", "default dialogue");

            // Creamos el array vacío para los replacements
            newDialogue.putArray("replaceWordTexts");

            // 2. CREAR EL BLOQUE VISUAL
            // Usamos tu método existente para generar la UI de este nuevo JSON
            int newIndex = subtitulosArray.size() - 1; // Es el último elemento
            GridPane nuevoBloque = crearBloqueSubtituloVisual(newDialogue, newIndex);

            // 3. AÑADIRLO A LA PANTALLA
            subtitlesContainer.getChildren().add(nuevoBloque);

            // (Opcional) Refrescar el layout por si está en pantalla completa
            javafx.application.Platform.runLater(() -> {
                subtitlesContainer.requestLayout();
                // Hacer focus en el nuevo bloque añadido
                nuevoBloque.requestFocus();
            });
        }
    }

    @FXML
    public void moveSceneUp(javafx.event.ActionEvent event) {
        int selectedIndex = listCutscenes.getSelectionModel().getSelectedIndex();

        // Comprobamos que hay una escena seleccionada y no es la primera (ya no puede subir más)
        if (selectedIndex > 0 && cutScenesNode != null && cutScenesNode.isArray()) {
            ArrayNode scenesArray = (ArrayNode) cutScenesNode;

            // 1. Movemos el objeto internamente en el JSON
            JsonNode sceneToMove = scenesArray.remove(selectedIndex);
            scenesArray.insert(selectedIndex - 1, sceneToMove);

            // 2. Actualizamos la selección en la interfaz
            // Al cambiar el índice, el Listener que pusimos antes en el ListView se disparará
            // automáticamente, cargando los diálogos en su nueva posición.
            listCutscenes.getSelectionModel().select(selectedIndex - 1);
        }
    }

    @FXML
    public void moveSceneDown(javafx.event.ActionEvent event) {
        int selectedIndex = listCutscenes.getSelectionModel().getSelectedIndex();

        // Comprobamos que hay selección y no es la última escena de la lista
        if (selectedIndex >= 0 && selectedIndex < listCutscenes.getItems().size() - 1 && cutScenesNode != null && cutScenesNode.isArray()) {
            ArrayNode scenesArray = (ArrayNode) cutScenesNode;

            // 1. Movemos el objeto internamente en el JSON
            JsonNode sceneToMove = scenesArray.remove(selectedIndex);
            scenesArray.insert(selectedIndex + 1, sceneToMove);

            // 2. Actualizamos la selección en la interfaz
            listCutscenes.getSelectionModel().select(selectedIndex + 1);
        }
    }

    @FXML
    public void duplicateSelectedScene(javafx.event.ActionEvent event) {
        int selectedIndex = listCutscenes.getSelectionModel().getSelectedIndex();

        // 1. Comprobamos que hay una escena seleccionada y que el array JSON existe
        if (selectedIndex >= 0 && cutScenesNode != null && cutScenesNode.isArray()) {
            ArrayNode scenesArray = (ArrayNode) cutScenesNode;

            // 2. Obtenemos la escena original de la que vamos a extraer la música
            JsonNode originalScene = scenesArray.get(selectedIndex);

            // 3. Extraemos la BGM de la escena seleccionada.
            // Si por algún motivo no existe, le ponemos un valor por defecto.
            String originalBgmKey = "BGM_M2011";
            if (originalScene.has("bGM") && originalScene.path("bGM").has("key")) {
                originalBgmKey = originalScene.path("bGM").path("key").asText();
            }

            // 4. Creamos el template de la nueva escena como un String de texto.
            // Insertamos la música original que acabamos de extraer y fijamos la picture a "None".
            String newSceneJsonString = "{\n" +
                    "  \"characters\": [],\n" +
                    "  \"camera\": {\n" +
                    "    \"camera\": { \"key\": \"CAM_8000_00\" },\n" +
                    "    \"bVariablePlayRate\": false\n" +
                    "  },\n" +
                    "  \"situation\": {\n" +
                    "    \"key\": \"SIT_8000_00\"\n" +
                    "  },\n" +
                    "  \"effect\": {\n" +
                    "    \"effect\": { \"key\": \"None\" },\n" +
                    "    \"bPlaySlowTriggerFlashEffect\": true\n" +
                    "  },\n" +
                    "  \"bGM\": {\n" +
                    "    \"key\": \"" + originalBgmKey + "\"\n" +  // Aquí inyectamos la BGM dinámica
                    "  },\n" +
                    "  \"subtitles\": [\n" +
                    "    {\n" +
                    "      \"speakerText\": { \"key\": \"None\" },\n" +
                    "      \"baseText\": { \"key\": \"Default Text\" },\n" +
                    "      \"replaceWordTexts\": []\n" +
                    "    }\n" +
                    "  ],\n" +
                    "  \"slowStartFrame\": -1,\n" +
                    "  \"picture\": {\n" +
                    "    \"key\": \"None\"\n" + // Picture fijada a None
                    "  },\n" +
                    "  \"layer\": {\n" +
                    "    \"key\": \"None\"\n" + // Layer (effects...) a None
                    "  },\n" +
                    "  \"embeddedThumbnail\": {\n" +
                    "    \"key\": \"None\"\n" +
                    "  }\n" +
                    "}";

            try {
                // 5. Instanciamos un ObjectMapper para convertir el texto plano a un JsonNode real
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                JsonNode newSceneNode = mapper.readTree(newSceneJsonString);

                // 6. Añadimos la nueva escena instanciada al final del array JSON
                scenesArray.add(newSceneNode);

                // 7. Actualizamos la lista visual de la izquierda
                int newSceneNumber = listCutscenes.getItems().size() + 1;
                listCutscenes.getItems().add("Scene " + newSceneNumber);

                // 8. Seleccionamos automáticamente la nueva escena
                // (Esto disparará el listener y dibujará los bloques visuales en pantalla)
                listCutscenes.getSelectionModel().select(listCutscenes.getItems().size() - 1);

            } catch (Exception e) {
                e.printStackTrace();
                System.err.println("Error al procesar el template de la nueva escena.");
            }
        }
    }

    @FXML
    public void deleteSelectedScene(javafx.event.ActionEvent event) {
        int selectedIndex = listCutscenes.getSelectionModel().getSelectedIndex();

        // 1. Comprobamos que hay una selección válida y el array existe
        if (selectedIndex >= 0 && cutScenesNode != null && cutScenesNode.isArray()) {
            ArrayNode scenesArray = (ArrayNode) cutScenesNode;

            // 2. CONDICIÓN: Bloquear si es la única escena que queda
            if (scenesArray.size() <= 1) {
                Alert alerta = new Alert(Alert.AlertType.WARNING);
                alerta.setTitle("Acción no permitida");
                alerta.setHeaderText("No se puede eliminar la escena");
                alerta.setContentText("Debe quedar al menos una escena en la lista.");
                alerta.showAndWait();
                return; // Cortamos la ejecución aquí
            }

            // 3. Mostrar ventana de confirmación
            Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION);
            confirmacion.setTitle("Confirmar eliminación");
            confirmacion.setHeaderText("Vas a eliminar la Escena " + (selectedIndex + 1));
            confirmacion.setContentText("¿Estás seguro? Se borrarán todos sus diálogos y configuración y no se puede deshacer.");

            java.util.Optional<ButtonType> resultado = confirmacion.showAndWait();

            // 4. Si el usuario pulsa Aceptar
            if (resultado.isPresent() && resultado.get() == ButtonType.OK) {
                // Borrar del JSON en memoria
                scenesArray.remove(selectedIndex);

                // Reconstruir la lista visual para arreglar la numeración (1, 2, 3...)
                listCutscenes.getItems().clear();
                for (int i = 0; i < scenesArray.size(); i++) {
                    listCutscenes.getItems().add("Scene " + (i + 1));
                }

                // Seleccionar una escena nueva automáticamente (la anterior, o la primera si borramos la 1)
                int newSelectionIndex = (selectedIndex > 0) ? selectedIndex - 1 : 0;
                listCutscenes.getSelectionModel().select(newSelectionIndex);
            }
        }
    }
}
