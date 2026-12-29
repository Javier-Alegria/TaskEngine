package com.taskengine.taskengine;

import com.taskengine.taskengine.Lanzador.Lanzador;
import com.taskengine.taskengine.Lanzador.Lanzador.DestinoSalida;
import com.taskengine.taskengine.Lanzador.Lanzador.Estado;
import com.taskengine.taskengine.Lanzador.Lanzador.OrigenEntrada;
import com.taskengine.taskengine.bloques.Bloque;
import com.taskengine.taskengine.bloques.THCyclicBarrier.TecnicaThreadBarrier;
import com.taskengine.taskengine.bloques.TecnicaBloques;
import com.taskengine.taskengine.bloques.ThreadRunnable.TecnicaThread;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import java.io.File;
import java.io.FileWriter;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

import javafx.application.Platform;
import java.lang.Thread;


public class MainController {
    private static final String TEXT_ANALYZER = "Text Analyzer";
    private static final String PRIME_BENCHMARK = "Prime Benchmark";
    private static final String PIPELINE = "Pipeline: PrimeBenchMark -> TextAnalyzer";
    private static final String BENCHMARK_BLOQUES = "Prime Benchmark -> por bloques";

    // Variables para modo noche
    private static boolean modoNoche;

    // Textos de los ComboBox del panel 4 (deben coincidir con main-view.fxml)
    private static final String OPCION_CAPTURAR = "Capturar en la aplicación";
    private static final String OPCION_FICHERO = "Guardar en fichero";
    private static final String OPCION_DESCARTAR = "Descartar";
    private static final String STDIN_APLICACION = "Desde la aplicación";   // -> OrigenEntrada.DESDE_DATAFORGE
    private static final String STDIN_FICHERO = "Leer desde fichero";       // -> OrigenEntrada.FICHERO_ARGUMENTO

    private final DateTimeFormatter formatoTiempo = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    /** Una fila del monitor = un Lanzador = un proceso lanzado. */
    private final ObservableList<Lanzador> procesos = FXCollections.observableArrayList();

    // Lote en curso (lo que se lanzo con el ultimo "Iniciar ejecución")
    private final List<Lanzador> loteActual = new ArrayList<>();
    private final Deque<Lanzador> colaSecuencial = new ArrayDeque<>();

    // Variables de control de procesos
    private int procesosEjecutados = 0;
    private int procesosFinalizados = 0;
    private int procesosEnEjecucion = 0;
    private int procesosConError = 0;
    private int siguienteId = 1;

    // Contador del tiempo total del lote
    private long inicioTiempoTotal;
    private Timeline contadorTiempoTotal;

    private Thread monitor;
    private volatile boolean monitorActivo;
    private final ObservableList<Bloque> bloquesMonitor = FXCollections.observableArrayList();
    private TecnicaBloques tecnicaBloques;
    private Thread coordinadorBloques;
    private Timeline refrescoBloques;

    // Panel 1
    @FXML private ComboBox<String> cmbTarea;
    @FXML private Label lblDescripcion;

    @FXML private Button btnModoOscuro;

    // Panel 2
    @FXML private VBox configTextAnalyzer;
    @FXML private VBox configPrimeBenchmark;
    @FXML private VBox configPipe;
    @FXML private VBox cajaFichero;
    @FXML private VBox cajaTextoStdin;
    @FXML private TextField txtFichero;
    @FXML private TextField txtPalabra;
    @FXML private TextArea txtTextoStdin;
    @FXML private TextField txtLimiteN;
    @FXML private TextField txtLimiteNPipe;
    @FXML private TextField txtPalabraPipe;

        // 2.4 -> Benchmark por Bloques (NUEVO)
    @FXML private HBox configBenchBloques;
    @FXML private TextField txtLimiteN2;
    @FXML private TextField txtBloques;
    @FXML private TextField txtHilos;


    // Panel 3
    @FXML private ToggleButton tglParalelo;
    @FXML private Spinner<Integer> spnProcesos;
    @FXML private Button btnIniciar;
    @FXML private VBox cajaModo;

    // Panel 4
    @FXML private ComboBox<String> cmbStdout;
    @FXML private ComboBox<String> cmbStderr;
    @FXML private ComboBox<String> cmbStdin;
    @FXML private TextField txtArchivoStdout;
    @FXML private TextField txtArchivoStderr;
    @FXML private TitledPane tpRedirecciones;

    // Paneles 3 y 4 del Benchmark por Bloques
    @FXML private HBox cajaPanelesBenchBloques;
    @FXML private Button btnDetenerBloque;
    @FXML private ComboBox<String> cmbPrioridad;
    @FXML private ComboBox<String> cmbImplementacion;
    @FXML private TableView<Bloque> tablaMonitor;
    @FXML private TableColumn<Bloque, String> colBloque;
    @FXML private TableColumn<Bloque, String> colHilo;
    @FXML private TableColumn<Bloque, String> colEstadoBenchBloques;
    @FXML private TableColumn<Bloque, Integer> colPrioridad;
    @FXML private TableColumn<Bloque, Integer> colResultado;
    @FXML private TableColumn<Bloque, Long> colDuracion;

    @FXML private VBox cajaMonitorConBloques;

    // Panel 5
    @FXML private VBox cajaMonitor;

    @FXML private TableView<Lanzador> tblProcesos;
    @FXML private TableColumn<Lanzador, Integer> colId;
    @FXML private TableColumn<Lanzador, Long> colPid;
    @FXML private TableColumn<Lanzador, String> colTarea;
    @FXML private TableColumn<Lanzador, String> colParametros;
    @FXML private TableColumn<Lanzador, LocalTime> colInicio;
    @FXML private TableColumn<Lanzador, LocalTime> colFin;
    @FXML private TableColumn<Lanzador, Long> colTiempo;
    @FXML private TableColumn<Lanzador, Integer> colCodigoSalida;
    @FXML private TableColumn<Lanzador, Estado> colEstado;

    // Panel 6 y 7
    @FXML private TextArea txtStdout;
    @FXML private TextArea txtStderr;
    @FXML private Button btnLimpiarStdout;
    @FXML private Button btnLimpiarStderr;

    // Panel 8
    @FXML private Label lblEjecutados;
    @FXML private Label lblFinalizados;
    @FXML private Label lblEnEjecucion;
    @FXML private Label lblConError;
    @FXML private Label lblTiempoTotal;
    @FXML private ProgressBar pgbLote;
    @FXML private Label lblPorcentaje;

    // -- Boton de exportar resultados
    @FXML private Button btnExportar;
    @FXML private TextField txtFicheroExportar;
    @FXML private Button btnExaminarExportar;

    // Barra de tareas/footer
    @FXML private Label lblUsuario;
    @FXML private Label lblModo;
    @FXML private Label lblProcesos;
    @FXML private Label lblInicio;

    private static final boolean PRUEBA_BLQUEO = false;


    @FXML
    private void initialize() {
        configurarTabla();
        configurarTablaBloques();
        setHoraInicio();
        actualizarArchivos();
        actualizarEstadisticas();

        // las constantes son la unica fuente del texto
        cmbTarea.getItems().setAll(TEXT_ANALYZER, PRIME_BENCHMARK, PIPELINE, BENCHMARK_BLOQUES);
        cmbTarea.setValue(TEXT_ANALYZER);

        cmbTarea.valueProperty().addListener((obs, anterior, nueva) -> actualizarTarea(nueva));
        actualizarTarea(cmbTarea.getValue());

        crearThreadMonitor();

        modoNoche = false;
    }

    // =====================================================================
    //                         LANZAR EJECUCIONES
    // =====================================================================

    /** Boton "Iniciar ejecucion" (panel 3). */
    @FXML
    private void iniciarEjecucion() {
        if (BENCHMARK_BLOQUES.equals(cmbTarea.getValue())) {
            iniciarBenchmarkBloques();
            return;
        }
        if (hayLoteEnCurso()) {
            avisar("Ya hay una ejecución en curso. Espera a que termine o detén los procesos.");
            return;
        }

        //---------- 1. Comprobar la configuración de la GUI ----------
        String tarea = cmbTarea.getValue();
        String errorGUI = validarConfiguracion(tarea);
        if (errorGUI != null) {
            avisar(errorGUI);
            return;
        }

        // No se comprueba si el fichero existe ni si N es un numero valido:
        // lo detectan TextAnalyzer y PrimeBenchmark (stderr + codigo distinto de 0)
        DestinoSalida destinoOut = destinoDe(cmbStdout.getValue());
        DestinoSalida destinoErr = destinoDe(cmbStderr.getValue());
        File ficheroOut = ficheroDe(txtArchivoStdout);
        File ficheroErr = ficheroDe(txtArchivoStderr);


        // El Pipeline va aparte: un unico lanzamiento de dos procesos, sin modo secuencial/paralelo
        if (PIPELINE.equals(tarea) ) {
            lanzarPipeline(destinoOut,ficheroOut,destinoErr,ficheroErr);
            return;
        }

        spnProcesos.increment(0);                   // confirma el numero si se ha escrito a mano
        int n = spnProcesos.getValue();
        boolean paralelo = tglParalelo.isSelected();

        // ---------- 2. Crear una ejecucion (fila) por cada proceso ----------
        loteActual.clear();
        colaSecuencial.clear();
        for (int i = 0; i < n; i++) {

            Lanzador l = crearLanzador(tarea, siguienteId);
            l.setRedirecciones(destinoOut, ficheroOut, destinoErr, ficheroErr);

            if (i == 0) {   // todas tienen la misma configuracion: basta con validar la primera
                String error = l.validar();
                if (error != null) {
                    avisar(error);
                    return;
                }
            }
            siguienteId++;
            loteActual.add(l);
        }
        procesos.addAll(loteActual);
        tblProcesos.getSelectionModel().select(loteActual.get(0));

        // ---------- 3. Lanzar segun el modo ----------
        iniciarContadorTiempoTotal();
        if (paralelo) {
            for (Lanzador l : loteActual) {
                lanzar(l);                      // todos a la vez
            }
        } else {
            colaSecuencial.addAll(loteActual);  // de uno en uno
            lanzarSiguienteSecuencial();
        }

        // Arrancar el hilo
        iniciarMonitor();

        comprobarFinDeLote();
        actualizarEstadisticas();
        tblProcesos.refresh();
    }

    private void configurarTablaBloques() {
        tablaMonitor.setItems(bloquesMonitor);
        colBloque.setCellValueFactory(c -> new SimpleObjectProperty<>("B" + c.getValue().getNumero()
                + " [" + c.getValue().getInicio() + "-" + c.getValue().getFin() + "]"));
        colHilo.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getNombreHilo()));
        colEstadoBenchBloques.setCellValueFactory(c -> new SimpleObjectProperty<>(String.valueOf(c.getValue().getEstado())));
        colPrioridad.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPrioridad()));
        colResultado.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPrimos()));
        colDuracion.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getDuracionNs() / 1_000_000));
    }

    private void iniciarBenchmarkBloques() {
        String error = null;
        int n;
        int cantidadBloques;
        int cantidadHilos;
        if (STDIN_FICHERO.equals(cmbStdin.getValue())) {
            int[] valores = leerConfiguracionBloquesDesdeFichero();
            if (valores == null) return;
            n = valores[0]; cantidadBloques = valores[1]; cantidadHilos = valores[2];
        } else {
            error = validarConfiguracion(BENCHMARK_BLOQUES);
            if (error != null) { avisar(error); return; }
            try {
                n = Integer.parseInt(txtLimiteN2.getText().trim());
                cantidadBloques = Integer.parseInt(txtBloques.getText().trim());
                cantidadHilos = Integer.parseInt(txtHilos.getText().trim());
            } catch (NumberFormatException e) {
                avisar("Indica N, bloques e hilos con números enteros válidos."); return;
            }
        }
        String implementacion = cmbImplementacion.getValue();

        Set<String> implementacionesDisponibles = Set.of(
                "Thread / Runnable",
                "Thread / Runnable + CyclicBarrier"
        );

        if (!implementacionesDisponibles.contains(implementacion)){
            avisar("Debes seleccionar una implementación disponible");
            return;
        }
        try {
            int prioridad = Integer.parseInt(cmbPrioridad.getValue().substring(0, cmbPrioridad.getValue().indexOf(' ')));
            if (n < 2 || cantidadBloques < 1 || cantidadHilos < 1) throw new NumberFormatException();
            if (hayBenchmarkBloquesActivo()) { avisar("El benchmark por bloques ya está en ejecución."); return; }

            bloquesMonitor.setAll(Bloque.dividir(n, cantidadBloques));

            tecnicaBloques = switch (implementacion) {
                case "Thread / Runnable" ->
                        new TecnicaThread(bloquesMonitor, cantidadHilos, prioridad);
                case "Thread / Runnable + CyclicBarrier" ->
                        new TecnicaThreadBarrier(bloquesMonitor, cantidadHilos, prioridad);
                default -> throw new IllegalArgumentException(
                        "Implementación no disponible: " + implementacion
                );
            };

            btnDetenerBloque.setDisable(false);
            txtStdout.clear(); txtStderr.clear();
            txtStdout.setText("Benchmark por bloques en ejecución...");
            iniciarContadorTiempoTotal();
            refrescoBloques = new Timeline(new KeyFrame(Duration.millis(100), e -> tablaMonitor.refresh()));
            refrescoBloques.setCycleCount(Timeline.INDEFINITE);
            refrescoBloques.play();
            coordinadorBloques = new Thread(() -> {
                try {
                    int total = tecnicaBloques.ejecutar();
                    Platform.runLater(() -> txtStdout.setText("Total de números primos: " + total));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    Platform.runLater(() -> {
                        if (refrescoBloques != null) refrescoBloques.stop();
                        tablaMonitor.refresh(); btnDetenerBloque.setDisable(true);
                        if (contadorTiempoTotal != null) contadorTiempoTotal.stop();
                    });
                }
            }, "coordinador-bloques");
            coordinadorBloques.setDaemon(true);
            coordinadorBloques.start();
        } catch (NumberFormatException e) {
            avisar("N debe ser al menos 2, y bloques e hilos deben ser enteros positivos.");
        }
    }

    private int[] leerConfiguracionBloquesDesdeFichero() {
        String ruta = txtFichero.getText().trim();
        if (ruta.isEmpty()) { avisar("Selecciona el fichero de entrada."); return null; }
        try (BufferedReader lector = new BufferedReader(new FileReader(ruta))) {
            String lineaN = lector.readLine();
            String lineaBloques = lector.readLine();
            String lineaHilos = lector.readLine();
            if (lineaN == null || lineaBloques == null || lineaHilos == null || lector.readLine() != null) {
                avisar("El fichero debe contener exactamente 3 líneas: N, bloques y número de hilos.");
                return null;
            }
            int n = Integer.parseInt(lineaN.trim());
            int bloques = Integer.parseInt(lineaBloques.trim());
            int hilos = Integer.parseInt(lineaHilos.trim());
            if (n < 2 || bloques < 1 || hilos < 1) throw new NumberFormatException();
            return new int[]{n, bloques, hilos};
        } catch (IOException | NumberFormatException e) {
            avisar("El fichero debe tener tres líneas con enteros válidos: N (mínimo 2), bloques e hilos (mínimo 1).");
            return null;
        }
    }

    private boolean hayBenchmarkBloquesActivo() {
        return coordinadorBloques != null && coordinadorBloques.isAlive();
    }

    private void iniciarMonitor() {
        if (monitor == null || !monitor.isAlive()) {
            monitorActivo = true;

            crearThreadMonitor();
            monitor.start();
        } else {
            System.err.println("El monitor '" + monitor.getName() + "' ya está activo.");
        }
    }

    /**
     * Crea el hilo que supervisa periódicamente los procesos en segundo plano.
     *
     * <p>El hilo llama a {@code revisarProcesosEnFondo()} mientras
     * {@code monitorActivo} sea {@code true}, y espera 100 milisegundos entre
     * revisiones. Si se interrumpe durante la espera, restaura el estado de
     * interrupción y finaliza el bucle.</p>
     *
     * <p>El hilo se configura como daemon para que no impida que la aplicación
     * termine cuando el resto de los hilos haya finalizado. Este método crea y
     * configura el hilo, pero no lo inicia.</p>
     */
    private void crearThreadMonitor() {
        monitor = new Thread(() -> { //La lambda contiene el trabajo que ese hilo repetirá.
            while (monitorActivo) {
                revisarProcesosEnFondo();

                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    monitorActivo = false;
                }
            }
        }, "monitor-procesos");

        monitor.setDaemon(true);
    }

    /** Lanza una ejecucion y actualiza los contadores
     * @return true si el proceso se ha creado */
    private boolean lanzar(Lanzador l) {
        boolean lanzado;
        try {
            l.iniciar();
            procesosEjecutados++;
            procesosEnEjecucion++;

            // Esto es solo para la pureba con waitFor()
            if (PRUEBA_BLQUEO){
                try {
                    l.esperarBloqueando();
                } catch (InterruptedException e) {

                }
            }
            lanzado = true;
        } catch (IOException e) {
            // start() ha fallado: no hay proceso, ni PID, ni codigo de salida. La fila queda en ERROR
            procesosConError++;
            mostrarSalidas(l);
            lanzado = false;
        }
        return lanzado;
    }

    /** Modo secuencial: lanza el siguiente de la cola que siga en espera */
    private void lanzarSiguienteSecuencial() {
        while (!colaSecuencial.isEmpty()) {
            Lanzador siguiente = colaSecuencial.poll();
            if (siguiente.getEstado() == Estado.EN_ESPERA && lanzar(siguiente)) {
                tblProcesos.getSelectionModel().select(siguiente);
                return;
            }
            // Si estaba cancelado o no se pudo lanzar, se pasa al siguiente
        }
    }


    private Lanzador crearLanzador(String tarea, int id){
        OrigenEntrada entrada;
        Lanzador proceso;
        if (cmbStdin.getValue().equals("Leer desde fichero")) {
            entrada = OrigenEntrada.FICHERO_ARGUMENTO;   // la ruta ira como argumento
        } else {
            entrada = OrigenEntrada.DESDE_DATAFORGE;     // el texto ira por stdin
        }

        if (PRIME_BENCHMARK.equals(tarea)) {
            proceso = Lanzador.primeBenchmark(id,entrada,txtFichero.getText().trim(),txtLimiteN.getText().trim());
        } else{
            proceso = Lanzador.textAnalyzer(id,entrada, txtFichero.getText().trim(),
                    txtTextoStdin.getText(),txtPalabra.getText().trim());
        }
        return proceso;
    }



    // =====================================================================
    //                 SEGUIMIENTO DE LOS PROCESOS
    // =====================================================================

    // La idea es que ese trabajo deje de ejecutarse en el hilo de JavaFX.
    /**
     * Recorre 'loteActual' y llama a 'l.actualizar()'. Ese metodo de 'Lanzador' comprueba si el proceso sigue
     * activo, recoge la salida disponible y detecta si ha terminado.
     */
    private void revisarProcesosEnFondo() {
        List<Lanzador> terminadosAhora = new ArrayList<>();

        for (Lanzador l : loteActual) {
            if (l.actualizar()) {
                terminadosAhora.add(l);
            }
        }

        Platform.runLater(() -> actualizarInterfazTrasRevision(terminadosAhora));
    }

    private void actualizarInterfazTrasRevision(List<Lanzador> terminadosAhora) {
        for (Lanzador l : terminadosAhora) {
            procesoTerminado(l);
        }

        Lanzador seleccionado = tblProcesos.getSelectionModel().getSelectedItem();
        if (seleccionado != null
                && (seleccionado.getEstado() == Estado.EJECUTANDO || !terminadosAhora.isEmpty())) {
            mostrarSalidas(seleccionado);
        }

        if (!terminadosAhora.isEmpty()) {
            tblProcesos.refresh();
            actualizarEstadisticas();
            comprobarFinDeLote();
        }
    }

    private void procesoTerminado(Lanzador l) {
        procesosEnEjecucion--;
        switch (l.getEstado()) {
            case FINALIZADO -> procesosFinalizados++;
            case ERROR -> procesosConError++;
            default -> { }   // CANCELADO: no cuenta ni como finalizado ni como error
        }

        // Modo secuencial: al terminar uno se lanza el siguiente (en paralelo la cola está vacia)
        if (!colaSecuencial.isEmpty()) {
            lanzarSiguienteSecuencial();
        }
    }

    /** Si todos los procesos del lote han terminado, para el Timeline y el contador */
    private void comprobarFinDeLote() {
        long terminados = loteActual.stream().filter(Lanzador::estaTerminado).count();
        double progreso = loteActual.isEmpty() ? 0 : (double) terminados / loteActual.size();
        pgbLote.setProgress(progreso);
        lblPorcentaje.setText(Math.round(progreso * 100) + "%");

        if (!hayLoteEnCurso()) {
            // Detener el hilo
            monitorActivo = false;

            monitor.interrupt();
            contadorTiempoTotal.stop();
        }
    }

    private boolean hayLoteEnCurso() {
        boolean loteEnCurso = false;
        for (Lanzador l : loteActual) {
            if (!l.estaTerminado()) {
                loteEnCurso = true;
            }
        }
        return loteEnCurso;
    }

    /**
     * Comprueba que la GUI tiene los datos minimos para la tarea elegida
     * Solo se comprueba que los campos no esten vacios: si el fichero no existe o N no es un numero
     * valido, lo detecta el programa externo (stderr + codigo distinto de 0)
     * @return null si esta bien, o el mensaje de aviso
     */
    private String validarConfiguracion(String tarea) {
        String error = null;
        boolean modoFichero = STDIN_FICHERO.equals(cmbStdin.getValue());
        String ruta = txtFichero.getText().trim();

        if (TEXT_ANALYZER.equals(tarea)) {
            if (txtPalabra.getText().trim().isEmpty()) {
                error = "Escribe la palabra a buscar.";
            } else if (modoFichero && ruta.isEmpty()) {
                error = "Indica el fichero de entrada (o elige stdin \"" + STDIN_APLICACION + "\")";
            }

        } else if (PRIME_BENCHMARK.equals(tarea)) {
            if (modoFichero) {
                // PrimeBenchmark -f <ruta>: N se lee de la primera línea del fichero
                if (ruta.isEmpty()) {
                    error = "Indica el fichero que contiene N (o elige stdin \"" + STDIN_APLICACION + "\")";
                }
            } else if (txtLimiteN.getText().trim().isEmpty()) {
                // PrimeBenchmark <N>
                error = "Escribe el límite N.";
            }

        } else if (PIPELINE.equals(tarea)) {
            if (txtLimiteNPipe.getText().trim().isEmpty()) {
                error = "Escribe el limite N para Prime Benchmark";
            } else if (txtPalabraPipe.getText().trim().isEmpty()) {
                error = "Escribe la palabra que buscara Text Analyzer";
            }
        }
        return error;
    }



    /** ================================================================================
     *  Pipeline: UN UNICO LANZAMIENTO DE 2 PROCESOS CONECTADOS A TRAVES DE UNA TUBERIA
     *  ================================================================================
     *   Prime Benchmark <N>  --stdout--> PIPE --stdin--> Text Analyzer <palabra>
     *    Cada proceso es un Lanzador (una fila del monitor) y el Timeline los revisa por separado
     *  - stdout: la opcion de la GUI se aplica a Text Analyzer, que es el que da el resultado final
     *    El stdout de Prime Benchmark siempre va a la tuberia (lo fija Lanzador.iniciarPipeline)
     *  - stderr: la opcion de la GUI se aplica a Text Analyzer. El de Prime Benchmark siempre se
     *    captura, para poder ver en su fila por qué ha fallado el primer proceso
     */
    private void lanzarPipeline(DestinoSalida destinoOut, File ficheroOut, DestinoSalida destinoErr, File ficheroErr) {
        Lanzador prime = Lanzador.primeBenchmark(siguienteId, OrigenEntrada.DESDE_DATAFORGE, null, txtLimiteNPipe.getText().trim());

        // Text Analyzer en modo stdin (solo la palabra como argumento): su stdin sera la tuberia
        Lanzador text = Lanzador.textAnalyzer(siguienteId + 1, OrigenEntrada.DESDE_DATAFORGE, null, null, txtPalabraPipe.getText().trim());

        prime.setRedirecciones(DestinoSalida.TUBERIA, null, DestinoSalida.CAPTURAR, null);
        text.setRedirecciones(destinoOut, ficheroOut, destinoErr, ficheroErr);

        String error = text.validar();   // ficheros de salida, si se han elegido
        if (error != null) {
            avisar(error);
            return;
        }

        siguienteId += 2;
        loteActual.clear();
        colaSecuencial.clear();
        loteActual.add(prime);
        loteActual.add(text);
        procesos.addAll(loteActual);
        tblProcesos.getSelectionModel().select(text);   // el resultado final es el de Text Analyzer

        iniciarContadorTiempoTotal();
        try {
            Lanzador.iniciarPipeline(prime, text);
            procesosEjecutados += 2;
            procesosEnEjecucion += 2;
        } catch (IOException e) {
            // No se ha podido crear alguno de los dos: startPipeline() no deja ninguno en marcha
            procesosConError += 2;
            mostrarSalidas(text);
        }

        iniciarMonitor();
        comprobarFinDeLote();
        actualizarEstadisticas();
        tblProcesos.refresh();
    }





    // =====================================================================
    //                      DETENER (Process.destroy())
    // =====================================================================

    /** Botón "Detener ejecucion" (panel 5): detiene el proceso de la fila seleccionada */
    @FXML
    private void detenerEjecucion() {
        Lanzador l = tblProcesos.getSelectionModel().getSelectedItem();
        if (l == null) {
            avisar("Selecciona en el monitor el proceso que quieres detener.");
            return;
        }
        if (l.estaTerminado()) {
            avisar("El proceso " + l.getId() + " ya ha terminado.");
            return;
        }

        l.detener();
        // Si estaba EJECUTANDO, el Timeline detectara en la proxima vuelta que ha terminado
        // y lo marcara como CANCELADO. Si estaba EN_ESPERA, ya esta cancelado
        tblProcesos.refresh();
        comprobarFinDeLote();
    }

    @FXML
    private void detenerEjecucionBloque() {
        if (tecnicaBloques != null) tecnicaBloques.detener();
        if (coordinadorBloques != null) coordinadorBloques.interrupt();
        if (refrescoBloques != null) refrescoBloques.stop();
        btnDetenerBloque.setDisable(true);
        tablaMonitor.refresh();
    }

    // =====================================================================
    //                    MOSTRAR SALIDAS (paneles 6 y 7)
    // =====================================================================

    /**
     * Muestra stdout y stderr de una ejecucion Solo se muestra texto si se eligio "Capturar";
     * si se eligio fichero o descartar, se muestra un aviso (el PDF pide no inventar contenido)
     */
    private void mostrarSalidas(Lanzador l) {
        if (l == null) {
            txtStdout.clear();
            txtStderr.clear();
            return;
        }

        txtStdout.setText(textoCanal("stdout", l.getDestinoStdout(), l.getFicheroStdout(), l.getStdout()));

        String err = textoCanal("stderr", l.getDestinoStderr(), l.getFicheroStderr(), l.getStderr());
        if (l.getErrorAlLanzar() != null) {
            err = l.getErrorAlLanzar() + "\n" + err;
        }
        txtStderr.setText(err);

        // Bajar el scroll al final para ver lo ultimo
        txtStdout.positionCaret(txtStdout.getLength());
        txtStderr.positionCaret(txtStderr.getLength());
    }

    private String textoCanal(String canal, DestinoSalida destino, File fichero, String capturado) {
        return switch (destino) {
            case CAPTURAR -> capturado;
            case FICHERO -> canal + " → FICHERO: salida guardada en\n" + fichero.getAbsolutePath();
            case DISCARD -> canal + " → DISCARD: salida descartada";
            case TUBERIA -> canal + " → TUBERIA: salida enviada por el pipe a la entrada estandar de Text Analyzer";
        };
    }

    /** Muestra un mensaje de la propia aplicacion (no de un proceso) en el panel stderr */
    private void avisar(String mensaje) {
        txtStderr.setText("[DataForge] " + mensaje);
    }










    // =====================================================================
    //                       CONFIGURACION DE LA GUI
    // =====================================================================

    public void activarDesactivarModoNoche() {
        // Invierte el estado actual para alternar entre el modo claro y el modo noche.
        modoNoche = !modoNoche;

        // Obtiene las clases CSS del botón y de la raíz de la ventana para actualizarlas.
        var clasesBoton = btnModoOscuro.getStyleClass();
        var clasesRaiz = btnModoOscuro.getScene().getRoot().getStyleClass();

        if (modoNoche) {
            // Al activar el modo noche, aplica sus estilos al botón y a toda la interfaz.
            clasesBoton.add("noche-activo");
            clasesRaiz.add("noche");
        } else {
            // Al desactivarlo, elimina esas clases y se recuperan los estilos normales.
            clasesBoton.remove("noche-activo");
            clasesRaiz.remove("noche");
        }
    }

    /**
     * Boton "Examinar..." del fichero de entrada campo 2
     */
    public void examinarFicheroLlamada1() {
        examinarFichero(txtFichero);
    }

    /**
     * Boton "Examinar..." del fichero de entrada campo 8 (Exportar resultados)
     */
    public void examinarFicheroLlamada2() {
        examinarFichero(txtFicheroExportar);
    }

    /**
     * Establece una ruta de un fichero al campo de texto rutaDeFichero indicada por una función auxiliar
     * @param rutaDeFichero TextField donde poner la ruta (Se indica por la función auxiliar examinarFicheroLlamada)
     */
    @FXML
    private void examinarFichero(TextField rutaDeFichero) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Fichero de entrada");
        File datos = new File("src/datos");
        if (datos.isDirectory()) fc.setInitialDirectory(datos);

        File f = fc.showOpenDialog(rutaDeFichero.getScene().getWindow());
        if (f != null) rutaDeFichero.setText(f.getAbsolutePath());
    }

    /**
     * Al cambiar un ComboBox de redireccion. Si se elige "Guardar en fichero" para stdout/stderr,
     * se abre un selector de archivos y se muestra la ruta completa
     */
    @FXML
    private void cambiarRedireccion(ActionEvent evento) {
        Object origen = evento.getSource();
        if (origen == cmbStdout && OPCION_FICHERO.equals(cmbStdout.getValue())) {
            elegirFicheroSalida(txtArchivoStdout, "stdout");

        } else if (origen == cmbStderr && OPCION_FICHERO.equals(cmbStderr.getValue())) {
            elegirFicheroSalida(txtArchivoStderr, "stderr");
        }
        actualizarArchivos();
    }

    private void elegirFicheroSalida(TextField destino, String canal) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Fichero de destino para " + canal);
        fc.setInitialFileName(canal + ".txt");
        File datos = new File("src/datos");
        if (datos.isDirectory()) fc.setInitialDirectory(datos);

        File f = fc.showSaveDialog(destino.getScene().getWindow());
        if (f != null) {
            destino.setText(f.getAbsolutePath());
            tpRedirecciones.setExpanded(true);
        }
    }

    /** Muestra u oculta los campos segun las opciones de redirección elegidas */
    private void actualizarArchivos() {
        boolean verStdout = OPCION_FICHERO.equals(cmbStdout.getValue());
        boolean verStderr = OPCION_FICHERO.equals(cmbStderr.getValue());
        boolean modoFichero = STDIN_FICHERO.equals(cmbStdin.getValue());

        String tarea = cmbTarea.getValue();
        boolean esPipeline = PIPELINE.equals(tarea);
        boolean esBenchBloques = BENCHMARK_BLOQUES.equals(tarea);

        mostrar(txtArchivoStdout, verStdout);
        mostrar(txtArchivoStderr, verStderr);

        // Panel 2: en modo fichero se pide la ruta; en modo stdin, el texto a enviar
        mostrar(cajaFichero, modoFichero && !esPipeline);
        mostrar(cajaTextoStdin, !modoFichero && !esBenchBloques);

        // Limite N: solo con Prime Benchmark y stdin "Desde la aplicacion"
        mostrar(configPrimeBenchmark, PRIME_BENCHMARK.equals(tarea) && !modoFichero);
        mostrar(configBenchBloques, esBenchBloques && !modoFichero);
    }

    private void actualizarTarea(String tarea) {
        boolean esTextAnalyzer = TEXT_ANALYZER.equals(tarea);
        boolean esPrime = PRIME_BENCHMARK.equals(tarea);
        boolean esPipe = PIPELINE.equals(tarea);
        boolean esBenchBloques = BENCHMARK_BLOQUES.equals(tarea);

        //Panel 2: solo la configuracion de la tarea elegida

        mostrar(configTextAnalyzer, esTextAnalyzer);
        mostrar(configPrimeBenchmark, esPrime);
        mostrar(configPipe, esPipe);
        mostrar(configBenchBloques, esBenchBloques);

        // Muestra los paneles 3 y 4
        mostrar(cajaPanelesBenchBloques, esBenchBloques);
        // El Pipeline se lanza una sola vez: sin numero de procesos ni modo secuencial/paralelo
        mostrar(cajaModo, !esBenchBloques && !esPipe);
        mostrar(cajaMonitor, !esBenchBloques);
        mostrar(cajaMonitorConBloques, esBenchBloques);
        mostrar(btnDetenerBloque, esBenchBloques);

        if (esTextAnalyzer) {
            lblDescripcion.setText("Analiza un fichero de texto y devuelve estadisticas por la salida estandar");
        } else if (esPrime) {
            lblDescripcion.setText("Calcula los numeros primos hasta N y mide el tiempo de ejecucion");
        } else if (esPipe){
            lblDescripcion.setText("La salida de Prime Benchmark pasa por una tubería a Text Analyzer, " +
                    "que la analiza y busca la palabra indicada");
        } else {
            lblDescripcion.setText("Mismo cálculo que Prime Benchmark, " +
                    "para realizar el cálculo, se divide el intervalo 2..N en el número de bloques indicado en la configuración.");
        }

        actualizarArchivos();
    }

    private DestinoSalida destinoDe(String opcion) {
        if (OPCION_FICHERO.equals(opcion)) return DestinoSalida.FICHERO;
        if (OPCION_DESCARTAR.equals(opcion)) return DestinoSalida.DISCARD;
        return DestinoSalida.CAPTURAR;
    }

    private File ficheroDe(TextField campo) {
        String texto = campo.getText().trim();
        return texto.isEmpty() ? null : new File(texto);
    }

    private void actualizarEstadisticas() {
        lblEjecutados.setText(String.valueOf(procesosEjecutados));
        lblFinalizados.setText(String.valueOf(procesosFinalizados));
        lblEnEjecucion.setText(String.valueOf(procesosEnEjecucion));
        lblConError.setText(String.valueOf(procesosConError));
        // Para el footer
        lblProcesos.setText("Procesos: " + procesosEjecutados);
    }


    private void iniciarContadorTiempoTotal() {
        if (contadorTiempoTotal != null) {
            contadorTiempoTotal.stop();
        }

        inicioTiempoTotal = System.nanoTime();

        contadorTiempoTotal = new Timeline(
                new KeyFrame(Duration.millis(100), evento -> {
                    long tiempoMs = (System.nanoTime() - inicioTiempoTotal) / 1_000_000;

                    long horas = tiempoMs / 3_600_000;
                    long minutos = (tiempoMs % 3_600_000) / 60_000;
                    long segundos = (tiempoMs % 60_000) / 1_000;
                    long milisegundos = tiempoMs % 1_000;

                    lblTiempoTotal.setText(String.format("%02d:%02d:%02d.%03d",
                            horas, minutos, segundos, milisegundos));
                })
        );

        contadorTiempoTotal.setCycleCount(Timeline.INDEFINITE);
        contadorTiempoTotal.play();
    }

    private void configurarTabla() {
        tblProcesos.setItems(procesos);

        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        colPid.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getPid()));
        colTarea.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTarea()));
        colParametros.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getParametros()));
        colInicio.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getInicio()));
        colFin.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getFin()));
        colTiempo.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getTiempoMs()));
        colCodigoSalida.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCodigoSalida()));
        colEstado.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getEstado()));

        // Al seleccionar una fila se muestran su stdout y su stderr
        tblProcesos.getSelectionModel().selectedItemProperty()
                .addListener((obs, anterior, seleccionado) -> mostrarSalidas(seleccionado));
    }

    // ======================  EXPORTAR RESULTADOS BTN ========================

    /**
     * Exporta los resultados de ejecucion a un fichero
     * En el momento que sue cumplen algun if el metodo termina ahi
     */
    public void onExportarResultados() {
        String ruta = txtFicheroExportar.getText().trim();

        if (ruta.isEmpty()) {
            avisar("La ruta esta vacia");
            return;
        }

        File ficheroResultados = new File(ruta);

        // Comprobaciones del fichero
        if (ficheroResultados.isDirectory()) {
            avisar("La ruta indicada debe ser un fichero, no un directorio");
            return;
        }

        if (ficheroResultados.exists()) {
            if(!ficheroResultados.canWrite()) {
                avisar("No hay permisos de escritura para el archivo indicado");
                return;
            }
        } else {
            // Comprobar que la carpeta donde se creara existe y se puede escribir en ella
            File carpeta = ficheroResultados.getAbsoluteFile().getParentFile();

            if (carpeta == null || !carpeta.isDirectory() || !carpeta.canWrite()) {
                avisar("La carpeta no existe o no se puede escribir en ella");
                return;
            }
        }

        String resultadosTexto = "--- Resultados de ejecucion ---\n" +
                "Procesos ejecutados: " + procesosEjecutados + "\n" +
                "Procesos finalizados: " + procesosFinalizados + "\n" +
                "Procesos en ejecucion: " + procesosEnEjecucion + "\n" +
                "Procesos con error: " + procesosConError + "\n" +
                "Tiempo total (Ultimo lote): " + lblTiempoTotal.getText();

        int bloquesEjecutados = tecnicaBloques == null ? 0 : bloquesMonitor.size();
        int bloquesFinalizados = 0;
        int bloquesEnEjecucion = 0;
        int bloquesConError = 0;
        for (Bloque bloque : bloquesMonitor) {
            if (bloque.getEstado() == Bloque.Estado.FINALIZADO) bloquesFinalizados++;
            else if (bloque.getEstado() == Bloque.Estado.EJECUTANDO) bloquesEnEjecucion++;
            else if (bloque.getEstado() == Bloque.Estado.ERROR) bloquesConError++;
        }

        resultadosTexto += "\n\n--- Procesos con bloques ---\n\n" +
                "Procesos ejecutados con bloques: " + bloquesEjecutados + "\n" +
                "Procesos finalizados con bloques: " + bloquesFinalizados + "\n" +
                "Procesos en ejecucion con bloques: " + bloquesEnEjecucion + "\n" +
                "Procesos con error con bloques: " + bloquesConError;

        escribirFichero(ruta, resultadosTexto);
    }

    /**
     * Escribe texto en un fichero indicando la ruta (No valida si el fichero existe, solo escribe)
     * @param ruta ruta del fichero
     * @param texto texto a escribir en el fichero
     */
    private void escribirFichero(String ruta, String texto) {
        try (FileWriter fw = new FileWriter(ruta, false)) {
            fw.write(texto);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // =====================================================================
    //                       METODOS AUXILIARES
    // =====================================================================

    /**
     * Actualiza el texto de 'modo' en el Footer según el botón pulsado
     * @param actionEvent acción evento
     */
    public void actualizarModoFooter(ActionEvent actionEvent) {
        ToggleButton botonPulsado = (ToggleButton) actionEvent.getSource();
        lblModo.setText("Modo: " + botonPulsado.getText());
    }

    /**
     * Establece la hora del Footer a la hora en la que se inicia el sistema
     */
    private void setHoraInicio() {
        lblInicio.setText("Inicio: " + LocalTime.now().format(formatoTiempo));
    }

    /**
     * Borra el texto de la salida por la aplicación
     * @param actionEvent 
     */
    public void limpiarTexto(ActionEvent actionEvent) {
        Button botonPulsado = (Button) actionEvent.getSource();

        if (botonPulsado == btnLimpiarStdout) {
            txtStdout.clear();
        } else if (botonPulsado == btnLimpiarStderr) {
            txtStderr.clear();
        }
    }

    // ======================  CAMBIAR TAREA (TEXT ANALYZER O BENCHMARK) ========================

    /**
     * Segun la configuración del panle 2, muestra una cosa u otra
     * @param nodo Cada elemento individual de la interfaz gráfica
     * @param visible True si se pone visible
     */
    private void mostrar(javafx.scene.Node nodo, boolean visible) {
        nodo.setVisible(visible);
        nodo.setManaged(visible);
    }
}
