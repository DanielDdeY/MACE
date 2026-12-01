package com.mace.presentation.view;

import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import com.mace.application.usecase.TerminationResult;
import com.mace.application.usecase.TerminationStatus;
import com.mace.domain.model.AlertLevel;
import com.mace.domain.model.DeviceIdentity;
import com.mace.domain.model.GpuAdapterId;
import com.mace.domain.model.MetricState;
import com.mace.domain.model.ProcessIdentity;
import com.mace.domain.model.ResponsivenessResult;
import com.mace.domain.model.SensorProvider;
import com.mace.presentation.view.component.Chamfer;
import com.mace.presentation.view.component.CpuThermometer;
import com.mace.presentation.view.component.GaugeCard;
import com.mace.presentation.view.component.GpuCard;
import com.mace.presentation.view.component.BlackboxHistoryPane;
import com.mace.presentation.view.component.MetricCard;
import com.mace.presentation.view.component.NavIcon;
import com.mace.presentation.view.component.RingGauge;
import com.mace.presentation.view.hud.HudPane;
import com.mace.presentation.viewmodel.AlertItemViewModel;
import com.mace.presentation.viewmodel.BlackboxHistoryViewModel;
import com.mace.presentation.viewmodel.GpuCardViewModel;
import com.mace.presentation.viewmodel.HealthSummary;
import com.mace.presentation.viewmodel.MainDashboardViewModel;
import com.mace.presentation.viewmodel.MetricDisplay;
import com.mace.presentation.viewmodel.MetricHistory;
import com.mace.presentation.viewmodel.ProcessMemorySummary;
import com.mace.presentation.viewmodel.ProcessRow;
import com.mace.presentation.viewmodel.ProcessTableViewModel;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.prefs.Preferences;
import java.util.stream.Collectors;

/** Vista del único flujo V2: cada tarjeta y gráfico reutiliza datos del mismo sondeo. */
public final class MainDashboardController {

    private static final int PIE_PROCESS_LIMIT = 8;
    private static final DateTimeFormatter ALERT_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String SOURCE_SEPARATOR = " · ";
    private static final String LIGHT_THEME = "theme-light";
    private static final String LIGHT_THEME_PREFERENCE = "lightTheme";

    @FXML private BorderPane rootPane;
    @FXML private HBox themeRow;
    @FXML private HBox deviceHero;
    @FXML private StackPane heroEmblem;
    @FXML private HBox sourceChip;
    @FXML private Label dataSourceDetailLabel;
    @FXML private Label deviceNameLabel;
    @FXML private Label processorNameLabel;
    @FXML private Label heroGpuLabel;
    @FXML private Label heroMemoryLabel;
    @FXML private Label heroSystemLabel;
    @FXML private Label heroSensorsLabel;
    @FXML private HBox healthPill;
    @FXML private Label healthHeadline;
    @FXML private Label healthDetail;
    @FXML private Button healthAction;
    @FXML private Label homeProcessTitle;
    @FXML private HBox homeProcessTile;

    @FXML private ToggleButton navHome;
    @FXML private ToggleButton navCpu;
    @FXML private ToggleButton navGpu;
    @FXML private ToggleButton navRam;
    @FXML private ToggleButton navHistorial;
    @FXML private ToggleButton navAlerts;
    @FXML private ToggleButton navProcesos;
    @FXML private ToggleButton navBlackbox;
    @FXML private ToggleButton navHud;
    @FXML private Label dataSourceLabel;

    @FXML private ScrollPane paneHome;
    @FXML private ScrollPane paneCpu;
    @FXML private ScrollPane paneGpu;
    @FXML private ScrollPane paneRam;
    @FXML private ScrollPane paneHistorial;
    @FXML private VBox paneAlerts;
    @FXML private VBox paneProcesos;
    @FXML private ScrollPane paneBlackbox;
    @FXML private VBox paneHud;

    @FXML private Label cpuVendorLabel;
    @FXML private Label cpuProviderLabel;
    @FXML private Label homeProcessCountLabel;
    @FXML private Label homeProcessMemoryLabel;
    @FXML private Label homeInventoryLabel;
    @FXML private FlowPane homeMetricsPane;
    @FXML private FlowPane cpuMetricsPane;
    @FXML private FlowPane ramMetricsPane;
    @FXML private Label cpuStatusLabel;
    @FXML private Label cpuMaxLabel;
    @FXML private Label cpuAvgLabel;
    @FXML private Label gpuEmptyLabel;
    @FXML private VBox gpuCardsBox;

    @FXML private LineChart<Number, Number> cpuTempChart;
    @FXML private LineChart<Number, Number> cpuUsageChart;
    @FXML private LineChart<Number, Number> gpuTempChart;
    @FXML private LineChart<Number, Number> gpuUsageChart;
    @FXML private ComboBox<GpuCardViewModel> gpuSelector;
    @FXML private Label blackboxStatusLabel;
    @FXML private Label blackboxCountsLabel;
    @FXML private Label blackboxLocationLabel;
    @FXML private VBox blackboxExplorerBox;
    @FXML private Button blackboxHelpButton;

    @FXML private Label alertSummaryLabel;
    @FXML private Button alertsHelpButton;
    @FXML private ListView<AlertItemViewModel> alertList;

    @FXML private TextField searchProcesos;
    @FXML private Label inventoryStatusLabel;
    @FXML private TableView<ProcessRow> tablaProcesos;
    @FXML private TableColumn<ProcessRow, Number> procPidColumn;
    @FXML private TableColumn<ProcessRow, String> procNombreColumn;
    @FXML private TableColumn<ProcessRow, String> procRutaColumn;
    @FXML private TableColumn<ProcessRow, Number> procMemoriaColumn;
    @FXML private TableColumn<ProcessRow, String> procResponseColumn;
    @FXML private TableColumn<ProcessRow, Void> procAccionColumn;
    @FXML private PieChart memoryPieChart;
    @FXML private Label ramTotalLabel;
    @FXML private Label ramCountLabel;

    private final MainDashboardViewModel dashboardViewModel;
    private final BlackboxHistoryViewModel blackboxHistory;
    private final Map<GpuAdapterId, GpuCard> gpuCardsById = new HashMap<>();
    private final List<MetricCard> metricCards = new ArrayList<>();
    private ProcessTableViewModel procesosViewModel;
    private HudPane hudPane;
    private GpuCardViewModel selectedGpu;
    private GpuAdapterId selectedGpuId;
    private boolean hasReceivedInventory;

    private final ListChangeListener<MetricHistory.Point> selectedTempListener = change ->
            renderChart(gpuTempChart, selectedGpu == null ? null : selectedGpu.temperatureHistory());
    private final ListChangeListener<MetricHistory.Point> selectedUsageListener = change ->
            renderChart(gpuUsageChart, selectedGpu == null ? null : selectedGpu.usageHistory());
    private final Optional<PawnIoInstallAction> pawnIoInstall;
    private final List<Button> pawnIoButtons = new ArrayList<>();
    private boolean pawnIoInstalling;
    private final DeviceIdentity deviceIdentity;
    private final List<AutoCloseable> gauges = new ArrayList<>();
    private final Preferences preferences = Preferences.userNodeForPackage(MainDashboardController.class);
    private final Region heroScan = new Region();
    private Node currentSection;
    private ScaleTransition criticalPulse;

    public MainDashboardController(MainDashboardViewModel dashboardViewModel, Path blackboxDirectory) {
        this(dashboardViewModel, blackboxDirectory, Optional.empty());
    }

    public MainDashboardController(MainDashboardViewModel dashboardViewModel, Path blackboxDirectory,
                                   Optional<PawnIoInstallAction> pawnIoInstall) {
        this(dashboardViewModel, blackboxDirectory, pawnIoInstall, DeviceIdentity.unknown());
    }

    /** @param deviceIdentity identidad leída una vez al abrir; solo se muestra, nunca se envía */
    public MainDashboardController(MainDashboardViewModel dashboardViewModel, Path blackboxDirectory,
                                   Optional<PawnIoInstallAction> pawnIoInstall, DeviceIdentity deviceIdentity) {
        this.dashboardViewModel = Objects.requireNonNull(dashboardViewModel, "dashboardViewModel no puede ser null");
        this.blackboxHistory = new BlackboxHistoryViewModel(blackboxDirectory,
                () -> dashboardViewModel.blackboxStatsProperty().get());
        this.pawnIoInstall = Objects.requireNonNull(pawnIoInstall, "pawnIoInstall no puede ser null");
        this.deviceIdentity = Objects.requireNonNull(deviceIdentity, "deviceIdentity no puede ser null");
    }

    @FXML
    public void initialize() {
        configureTheme();
        configureNavigation();
        configureHero();
        configureHome();
        configureCpu();
        configureGpus();
        configureRam();
        configureHistory();
        configureAlerts();
        configureProcesses();
        configureBlackbox();
        hudPane = new HudPane(dashboardViewModel);
        paneHud.getChildren().add(hudPane);
        shapePanels();
        bindBlackbox();
        dashboardViewModel.start();
    }

    private void configureNavigation() {
        navHome.setGraphic(NavIcon.home());
        navCpu.setGraphic(NavIcon.cpu());
        navGpu.setGraphic(NavIcon.gpu());
        navRam.setGraphic(NavIcon.ram());
        navProcesos.setGraphic(NavIcon.procesos());
        navHistorial.setGraphic(NavIcon.historial());
        navAlerts.setGraphic(NavIcon.alerts());
        navBlackbox.setGraphic(NavIcon.blackbox());
        navHud.setGraphic(NavIcon.hud());
        ToggleGroup group = new ToggleGroup();
        for (ToggleButton button : List.of(navHome, navCpu, navGpu, navRam,
                navProcesos, navHistorial, navAlerts, navBlackbox, navHud)) {
            button.setToggleGroup(group);
        }
        navHome.setOnAction(e -> showSection(paneHome));
        navCpu.setOnAction(e -> showSection(paneCpu));
        navGpu.setOnAction(e -> showSection(paneGpu));
        navRam.setOnAction(e -> showSection(paneRam));
        navProcesos.setOnAction(e -> showSection(paneProcesos));
        navHistorial.setOnAction(e -> showSection(paneHistorial));
        navAlerts.setOnAction(e -> showSection(paneAlerts));
        navBlackbox.setOnAction(e -> {
            showSection(paneBlackbox);
            blackboxHistory.refresh();
        });
        navHud.setOnAction(e -> showSection(paneHud));
        group.selectedToggleProperty().addListener((obs, oldValue, next) -> {
            if (next == null && oldValue != null) oldValue.setSelected(true);
        });
        navHome.setSelected(true);
        showSection(paneHome);
    }

    private void showSection(Node section) {
        Node previous = currentSection;
        currentSection = section;
        for (Node node : List.of(paneHome, paneCpu, paneGpu, paneRam,
                paneProcesos, paneHistorial, paneAlerts, paneBlackbox, paneHud)) {
            boolean visible = node == section;
            node.setVisible(visible);
            node.setManaged(visible);
        }
        if (previous == null || previous == section || !MotionPreference.enabled()) return;
        // La página nueva entra con un fundido corto y un leve ascenso.
        FadeTransition fade = new FadeTransition(Duration.millis(200), section);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition rise = new TranslateTransition(Duration.millis(200), section);
        rise.setFromY(10);
        rise.setToY(0);
        ParallelTransition enter = new ParallelTransition(fade, rise);
        enter.setInterpolator(Interpolator.EASE_OUT);
        enter.play();
        if (section == paneHome) sweepConsole();
    }

    /** Tema oscuro por defecto; el claro se recuerda entre sesiones para este usuario de Windows. */
    private void configureTheme() {
        ToggleSwitch light = new ToggleSwitch("Tema claro");
        light.setSelected(preferences.getBoolean(LIGHT_THEME_PREFERENCE, false));
        light.selectedProperty().addListener((obs, previous, selected) -> {
            applyTheme(selected);
            preferences.putBoolean(LIGHT_THEME_PREFERENCE, selected);
            if (MotionPreference.enabled()) {
                FadeTransition fade = new FadeTransition(Duration.millis(240), rootPane.getCenter());
                fade.setFromValue(0.55);
                fade.setToValue(1);
                fade.play();
            }
        });
        themeRow.getChildren().add(light);
        applyTheme(light.isSelected());
    }

    private void applyTheme(boolean light) {
        rootPane.getStyleClass().remove(LIGHT_THEME);
        if (light) rootPane.getStyleClass().add(LIGHT_THEME);
        // Los diálogos (Alert) solo heredan la hoja del agente de usuario de AtlantaFX.
        Application.setUserAgentStylesheet((light ? new PrimerLight() : new PrimerDark()).getUserAgentStylesheet());
    }

    /**
     * Entrada al mostrar la ventana: la consola y las tarjetas de Inicio aparecen en cascada.
     * Es el único momento orquestado; después solo se anima lo que cambia.
     */
    public void playEntrance() {
        if (!MotionPreference.enabled()) return;
        List<Node> sequence = new ArrayList<>();
        sequence.add(deviceHero);
        sequence.addAll(homeMetricsPane.getChildren());
        for (int i = 0; i < sequence.size(); i++) {
            Node node = sequence.get(i);
            node.setOpacity(0);
            node.setTranslateY(16);
            FadeTransition fade = new FadeTransition(Duration.millis(420), node);
            fade.setToValue(1);
            TranslateTransition rise = new TranslateTransition(Duration.millis(420), node);
            rise.setToY(0);
            ParallelTransition enter = new ParallelTransition(fade, rise);
            enter.setInterpolator(Interpolator.EASE_OUT);
            enter.setDelay(Duration.millis(90L * i));
            enter.play();
        }
        sweepConsole();
    }

    /** Barrido del escáner por la consola: una sola pasada al entrar en Inicio, nunca en bucle. */
    private void sweepConsole() {
        if (!MotionPreference.enabled() || deviceHero.getHeight() <= 0) return;
        double inset = 30; // Fuera de las esquinas cortadas.
        heroScan.resizeRelocate(inset, 0, Math.max(0, deviceHero.getWidth() - 2 * inset), 2);
        heroScan.setVisible(true);
        Timeline sweep = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(heroScan.translateYProperty(), 6),
                        new KeyValue(heroScan.opacityProperty(), 0)),
                new KeyFrame(Duration.millis(160), new KeyValue(heroScan.opacityProperty(), 0.9)),
                new KeyFrame(Duration.millis(1000), new KeyValue(heroScan.opacityProperty(), 0.9)),
                new KeyFrame(Duration.millis(1200),
                        new KeyValue(heroScan.translateYProperty(), deviceHero.getHeight() - 8, Interpolator.EASE_BOTH),
                        new KeyValue(heroScan.opacityProperty(), 0)));
        sweep.setOnFinished(event -> heroScan.setVisible(false));
        sweep.play();
    }

    /** Esquinas cortadas en los paneles declarados en el FXML; los componentes las ponen solos. */
    private void shapePanels() {
        Chamfer.opposite(deviceHero, 26);
        Chamfer.topRight(sourceChip, 9);
        List<Node> sections = new ArrayList<>(List.of(paneAlerts, paneProcesos, paneHud));
        for (ScrollPane scroll : List.of(paneHome, paneCpu, paneGpu, paneRam, paneHistorial, paneBlackbox)) {
            // Antes de crear su skin, un ScrollPane no expone su contenido como hijo.
            sections.add(scroll.getContent());
        }
        for (Node section : sections) {
            for (String panel : List.of(".stat-card", ".chart-card", ".process-tile", ".hud-settings-card")) {
                section.lookupAll(panel).forEach(node -> Chamfer.topRight((Region) node, 14));
            }
        }
    }

    /** Cabecera de Inicio: el equipo con su nombre comercial y un resumen de su estado. */
    private void configureHero() {
        // En ventanas estrechas el emblema cede su sitio a los datos; los textos de salud no se cortan.
        deviceHero.widthProperty().addListener((obs, previous, width) -> {
            boolean roomy = width.doubleValue() >= 720;
            heroEmblem.setVisible(roomy);
            heroEmblem.setManaged(roomy);
        });
        for (Region text : List.of(healthHeadline, healthDetail, healthAction)) {
            text.setMinWidth(Region.USE_PREF_SIZE);
        }
        heroScan.getStyleClass().add("hero-scan");
        heroScan.setManaged(false);
        heroScan.setMouseTransparent(true);
        heroScan.setVisible(false);
        deviceHero.getChildren().add(heroScan);
        deviceNameLabel.setText(deviceIdentity.deviceName().isEmpty() ? "Tu equipo" : deviceIdentity.deviceName());
        processorNameLabel.textProperty().bind(dashboardViewModel.cpuVendorProperty().map(this::processorTitle));
        heroSystemLabel.setText(deviceIdentity.operatingSystem().isEmpty()
                ? System.getProperty("os.name", "Desconocido") : deviceIdentity.operatingSystem());
        heroMemoryLabel.textProperty().bind(dashboardViewModel.memoryTotalDisplayProperty().map(display ->
                display.isValid() ? display.text() + " de RAM" : display.text()));
        heroSensorsLabel.textProperty().bind(dashboardViewModel.cpuProviderProperty().map(provider ->
                SensorProvider.NONE.label().equals(provider) ? "Sin proveedor de sensores" : provider));
        dashboardViewModel.gpuCards().addListener((ListChangeListener<GpuCardViewModel>) change -> updateHeroGpus());
        dashboardViewModel.hardwareSequenceProperty().addListener((obs, previous, next) -> {
            updateHeroGpus();
            updateHealth();
        });
        dashboardViewModel.alerts().addListener((ListChangeListener<AlertItemViewModel>) change -> updateHealth());
        healthAction.setOnAction(event -> {
            navAlerts.setSelected(true);
            showSection(paneAlerts);
        });
        updateHeroGpus();
        updateHealth();
    }

    private String processorTitle(String vendor) {
        if (!deviceIdentity.processorName().isEmpty()) return deviceIdentity.processorName();
        return vendor == null || vendor.equals("Desconocido") ? "Procesador" : "Procesador " + vendor;
    }

    private void updateHeroGpus() {
        String names = dashboardViewModel.gpuCards().stream()
                .map(card -> card.readingProperty().get())
                .filter(Objects::nonNull)
                .map(reading -> reading.adapter().description())
                .collect(Collectors.joining("\n"));
        heroGpuLabel.setText(!names.isEmpty() ? names
                : dashboardViewModel.hardwareSequenceProperty().get() == 0 ? "Esperando datos" : "No se detectaron");
    }

    private void updateHealth() {
        HealthSummary summary = HealthSummary.from(dashboardViewModel.alerts(),
                dashboardViewModel.hardwareSequenceProperty().get() > 0);
        healthHeadline.setText(summary.headline());
        healthDetail.setText(summary.detail());
        healthPill.getStyleClass().removeAll("health-waiting", "health-ok", "health-warning", "health-critical");
        healthPill.getStyleClass().add("health-" + summary.level().name().toLowerCase(Locale.ROOT));
        boolean alertsActive = !dashboardViewModel.alerts().isEmpty();
        healthAction.setVisible(alertsActive);
        healthAction.setManaged(alertsActive);
        // Solo una temperatura crítica late: es lo único que debe llamar la atención sin que se pida.
        Node dot = healthPill.getChildren().getFirst();
        if (summary.level() == HealthSummary.Level.CRITICAL && MotionPreference.enabled()) {
            if (criticalPulse == null) {
                criticalPulse = new ScaleTransition(Duration.millis(650), dot);
                criticalPulse.setFromX(1);
                criticalPulse.setFromY(1);
                criticalPulse.setToX(1.8);
                criticalPulse.setToY(1.8);
                criticalPulse.setAutoReverse(true);
                criticalPulse.setCycleCount(Animation.INDEFINITE);
            }
            if (criticalPulse.getStatus() != Animation.Status.RUNNING) criticalPulse.play();
        } else if (criticalPulse != null) {
            criticalPulse.stop();
            dot.setScaleX(1);
            dot.setScaleY(1);
        }
    }

    /**
     * Inicio: un anillo por componente. Cian para el procesador, violeta para los gráficos y azul
     * hielo para la memoria; la temperatura cambia a ámbar o rojo con los umbrales de las alertas.
     */
    private void configureHome() {
        var cpuTemperature = dashboardViewModel.cpuTemperatureDisplayProperty();
        var gpuTemperature = dashboardViewModel.gpuSummaryTemperatureDisplayProperty();
        var memoryPercent = dashboardViewModel.memoryUsedPercentDisplayProperty();
        List<GaugeCard> tiles = List.of(
                new GaugeCard("Procesador", NavIcon.cpu(),
                        new RingGauge(cpuTemperature, 100, 50, RingGauge::temperatureLevel), cpuTemperature,
                        dashboardViewModel.cpuUsageDisplayProperty().map(usage -> "Uso " + reading(usage)),
                        dashboardViewModel.cpuUsageDisplayProperty()),
                new GaugeCard("Gráficos", NavIcon.gpu(),
                        new RingGauge(gpuTemperature, 100, 50, RingGauge::temperatureLevel), gpuTemperature,
                        Bindings.createStringBinding(() -> dashboardViewModel.gpuSummaryNameProperty().get()
                                        + "\nUso " + reading(dashboardViewModel.gpuSummaryUsageDisplayProperty().get()),
                                dashboardViewModel.gpuSummaryNameProperty(),
                                dashboardViewModel.gpuSummaryUsageDisplayProperty()),
                        dashboardViewModel.gpuSummaryUsageDisplayProperty()),
                new GaugeCard("Memoria", NavIcon.ram(),
                        new RingGauge(memoryPercent, 100, 50, null), memoryPercent,
                        Bindings.createStringBinding(() -> reading(dashboardViewModel.memoryUsedDisplayProperty().get())
                                        + " de " + reading(dashboardViewModel.memoryTotalDisplayProperty().get()) + " en uso",
                                dashboardViewModel.memoryUsedDisplayProperty(),
                                dashboardViewModel.memoryTotalDisplayProperty()),
                        null));
        tiles.get(0).getStyleClass().add("tone-cpu");
        tiles.get(1).getStyleClass().add("tone-gpu");
        tiles.get(2).getStyleClass().add("tone-ram");
        gauges.addAll(tiles);
        homeMetricsPane.getChildren().addAll(0, tiles);
        homeMetricsPane.widthProperty().addListener((obs, previous, width) -> sizeTiles(width.doubleValue()));
        homeProcessTitle.setGraphic(NavIcon.procesos());
        homeProcessTitle.setGraphicTextGap(8);
        linkTile(tiles.get(0), navCpu, paneCpu);
        linkTile(tiles.get(1), navGpu, paneGpu);
        linkTile(tiles.get(2), navRam, paneRam);
        linkTile(homeProcessTile, navProcesos, paneProcesos);
        addPawnIoButton(homeMetricsPane);
        dashboardViewModel.getProcesses().addListener((ListChangeListener<ProcessRow>) change -> updateHomeProcesses());
        dashboardViewModel.processInventoryAvailableProperty().addListener((obs, previous, available) ->
                updateHomeProcesses());
        dashboardViewModel.monitoringSequenceProperty().addListener((obs, previous, next) ->
                updateHomeProcesses());
        updateHomeProcesses();
    }

    /** Dos columnas que llenan el ancho; una sola cuando no caben dos tarjetas legibles. */
    private void sizeTiles(double width) {
        double column = Math.floor((width - homeMetricsPane.getHgap()) / 2);
        double tile = column >= 260 ? column : width;
        for (Node node : homeMetricsPane.getChildren()) {
            if (node instanceof Region region && region.getStyleClass().contains("metric-card")) {
                region.setPrefWidth(tile);
            }
        }
    }

    /** Las tarjetas de Inicio abren su página, igual que su entrada del menú lateral. */
    private void linkTile(Node tile, ToggleButton nav, Node section) {
        tile.getStyleClass().add("tile-link");
        tile.setOnMouseClicked(event -> {
            nav.setSelected(true);
            showSection(section);
        });
    }

    private static String reading(MetricDisplay display) {
        return display == null || !display.isValid() ? "N/D" : display.text();
    }

    private void updateHomeProcesses() {
        int count = dashboardViewModel.getProcesses().size();
        boolean received = dashboardViewModel.monitoringSequenceProperty().get() > 0;
        boolean available = dashboardViewModel.processInventoryAvailableProperty().get();
        if (available) hasReceivedInventory = true;
        homeProcessCountLabel.setText(hasReceivedInventory ? String.valueOf(count) : "N/D");
        homeProcessMemoryLabel.setText(hasReceivedInventory
                ? String.format(Locale.ROOT, "Working Set: %.0f MiB",
                        ProcessMemorySummary.totalListedMebibytes(dashboardViewModel.getProcesses()))
                : "Working Set: N/D");
        homeInventoryLabel.setText(!received ? "Esperando inventario" : available
                ? "Inventario actualizado" : hasReceivedInventory
                ? "Último inventario conocido" : "Inventario no disponible");
    }

    private void configureCpu() {
        cpuVendorLabel.textProperty().bind(dashboardViewModel.cpuVendorProperty().map(v -> "Fabricante: " + v));
        cpuProviderLabel.textProperty().bind(dashboardViewModel.cpuProviderProperty().map(v -> "Proveedor: " + v));
        List<MetricCard> cpuCards = List.of(
                new MetricCard("Temperatura", dashboardViewModel.cpuTemperatureDisplayProperty()),
                new MetricCard("Uso", dashboardViewModel.cpuUsageDisplayProperty(), null,
                        dashboardViewModel.cpuUsageDisplayProperty()));
        metricCards.addAll(cpuCards);
        cpuMetricsPane.getChildren().addAll(cpuCards);
        // Termómetro de Yair (PR #39) junto a las dos tarjetas, con la misma lectura real.
        CpuThermometer thermometer = new CpuThermometer(dashboardViewModel.cpuTemperatureDisplayProperty());
        gauges.add(thermometer);
        cpuMetricsPane.getChildren().add(thermometer);
        addPawnIoButton(cpuMetricsPane);
        dashboardViewModel.cpuTemperatureDisplayProperty().addListener((obs, oldValue, next) -> updatePawnIoButtons());
        updatePawnIoButtons();
        dashboardViewModel.cpuTemperaturePoints().points().addListener(
                (ListChangeListener<MetricHistory.Point>) change -> updateCpuStats());
        dashboardViewModel.cpuTemperatureDisplayProperty().addListener((obs, oldValue, next) -> updateCpuStatus());
        dashboardViewModel.alerts().addListener((ListChangeListener<AlertItemViewModel>) change -> updateCpuStatus());
        updateCpuStatus();
        updateCpuStats();
    }

    private void configureRam() {
        List<MetricCard> ramCards = List.of(
                new MetricCard("Total", dashboardViewModel.memoryTotalDisplayProperty()),
                new MetricCard("En uso", dashboardViewModel.memoryUsedDisplayProperty()),
                new MetricCard("Disponible", dashboardViewModel.memoryAvailableDisplayProperty()),
                new MetricCard("Uso", dashboardViewModel.memoryUsedPercentDisplayProperty(), null,
                        dashboardViewModel.memoryUsedPercentDisplayProperty()));
        metricCards.addAll(ramCards);
        ramMetricsPane.getChildren().addAll(ramCards);
    }

    /** Botón visible solo si la temperatura de CPU falta por PawnIO y hay instalación completa. */
    private void addPawnIoButton(FlowPane pane) {
        if (pawnIoInstall.isEmpty()) {
            return;
        }
        Button button = new Button("Instalar PawnIO");
        button.getStyleClass().add("accent");
        button.setOnAction(event -> confirmAndInstallPawnIo());
        pawnIoButtons.add(button);
        pane.getChildren().add(button);
    }

    private void updatePawnIoButtons() {
        var temperature = dashboardViewModel.cpuTemperatureDisplayProperty().get();
        boolean show = temperature != null && temperature.state() == MetricState.PAWNIO_MISSING;
        for (Button button : pawnIoButtons) {
            button.setVisible(show);
            button.setManaged(show);
            button.setDisable(pawnIoInstalling);
            button.setText(pawnIoInstalling ? "Instalando PawnIO…" : "Instalar PawnIO");
        }
    }

    private void confirmAndInstallPawnIo() {
        if (pawnIoInstalling || pawnIoInstall.isEmpty()) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("MACE");
        confirm.setHeaderText("Instalar el controlador PawnIO");
        confirm.setContentText("MACE necesita PawnIO para leer la temperatura y la potencia de la CPU. "
                + "Se instalará el setup oficial incluido con MACE, después de comprobar su integridad "
                + "y su firma digital. Es un controlador del sistema: se conserva aunque desinstales MACE "
                + "y puede pedir reiniciar Windows.");
        if (confirm.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
            return;
        }
        pawnIoInstalling = true;
        updatePawnIoButtons();
        PawnIoInstallAction action = pawnIoInstall.get();
        Thread worker = new Thread(() -> {
            PawnIoInstallAction.Feedback feedback;
            try {
                feedback = action.install();
            } catch (RuntimeException e) {
                feedback = new PawnIoInstallAction.Feedback(false, "No se pudo instalar PawnIO.");
            }
            PawnIoInstallAction.Feedback result = feedback;
            Platform.runLater(() -> showPawnIoResult(result));
        }, "mace-pawnio-install");
        worker.setDaemon(true);
        worker.start();
    }

    private void showPawnIoResult(PawnIoInstallAction.Feedback feedback) {
        pawnIoInstalling = false;
        updatePawnIoButtons();
        Alert result = new Alert(feedback.succeeded() ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING);
        result.setTitle("MACE");
        result.setHeaderText(feedback.succeeded() ? "PawnIO" : "PawnIO no se instaló");
        result.setContentText(feedback.message());
        result.show();
    }

    private void updateCpuStatus() {
        cpuStatusLabel.getStyleClass().removeAll("status-ok", "status-warning", "status-critical", "status-muted");
        var temperature = dashboardViewModel.cpuTemperatureDisplayProperty().get();
        if (!temperature.isValid()) {
            cpuStatusLabel.setText(temperature.text());
            cpuStatusLabel.getStyleClass().add("status-muted");
            return;
        }
        AlertLevel level = dashboardViewModel.alerts().stream()
                .filter(alert -> alert.kind() == AlertItemViewModel.Kind.THERMAL && alert.gpuId().isEmpty())
                .flatMap(alert -> alert.thermalLevel().stream())
                .max(Enum::compareTo).orElse(AlertLevel.NONE);
        setThermalLabel(cpuStatusLabel, level);
    }

    private static void setThermalLabel(Label label, AlertLevel level) {
        if (level == AlertLevel.CRITICAL) {
            label.setText("Crítico");
            label.getStyleClass().add("status-critical");
        } else if (level == AlertLevel.WARNING) {
            label.setText("Advertencia");
            label.getStyleClass().add("status-warning");
        } else {
            label.setText("Normal");
            label.getStyleClass().add("status-ok");
        }
    }

    private void updateCpuStats() {
        List<Double> valid = dashboardViewModel.cpuTemperaturePoints().points().stream()
                .filter(MetricHistory.Point::isValid).map(point -> point.value().orElseThrow()).toList();
        cpuMaxLabel.setText(valid.isEmpty() ? "N/D" : String.format(Locale.ROOT, "%.1f °C",
                valid.stream().mapToDouble(Double::doubleValue).max().orElseThrow()));
        cpuAvgLabel.setText(valid.isEmpty() ? "N/D" : String.format(Locale.ROOT, "%.1f °C",
                valid.stream().mapToDouble(Double::doubleValue).average().orElseThrow()));
    }

    private void configureGpus() {
        dashboardViewModel.gpuCards().addListener((ListChangeListener<GpuCardViewModel>) change -> syncGpuCards());
        dashboardViewModel.alerts().addListener((ListChangeListener<AlertItemViewModel>) change -> updateGpuStatuses());
        dashboardViewModel.hardwareSequenceProperty().addListener((obs, previous, next) -> updateGpuEmptyState());
        syncGpuCards();
    }

    private void syncGpuCards() {
        List<GpuCardViewModel> models = dashboardViewModel.gpuCards();
        Map<GpuAdapterId, GpuCard> next = new HashMap<>();
        List<GpuCard> ordered = new ArrayList<>();
        for (GpuCardViewModel model : models) {
            GpuCard card = gpuCardsById.get(model.id());
            if (card == null || card.model() != model) {
                if (card != null) card.close();
                card = new GpuCard(model);
            }
            next.put(model.id(), card);
            ordered.add(card);
        }
        gpuCardsById.forEach((id, card) -> {
            if (!next.containsKey(id)) card.close();
        });
        gpuCardsById.clear();
        gpuCardsById.putAll(next);
        if (!gpuCardsBox.getChildren().equals(ordered)) {
            gpuCardsBox.getChildren().setAll(ordered);
        }
        updateGpuEmptyState();
        updateGpuStatuses();
        restoreGpuSelection();
    }

    private void updateGpuEmptyState() {
        boolean empty = dashboardViewModel.gpuCards().isEmpty();
        gpuEmptyLabel.setVisible(empty);
        gpuEmptyLabel.setManaged(empty);
        gpuEmptyLabel.setText(dashboardViewModel.hardwareSequenceProperty().get() == 0
                ? "Esperando la primera detección" : "No se detectaron GPU físicas");
    }

    private void updateGpuStatuses() {
        for (GpuCard card : gpuCardsById.values()) {
            AlertLevel level = dashboardViewModel.alerts().stream()
                    .filter(alert -> alert.kind() == AlertItemViewModel.Kind.THERMAL)
                    .filter(alert -> alert.gpuId().filter(card.model().id()::equals).isPresent())
                    .flatMap(alert -> alert.thermalLevel().stream())
                    .max(Enum::compareTo).orElse(AlertLevel.NONE);
            card.setThermalStatus(level);
        }
    }

    private void configureHistory() {
        watchHistory(cpuUsageChart, dashboardViewModel.cpuUsagePoints());
        watchHistory(cpuTempChart, dashboardViewModel.cpuTemperaturePoints());
        gpuSelector.setItems(dashboardViewModel.gpuCards());
        gpuSelector.setConverter(new StringConverter<>() {
            @Override public String toString(GpuCardViewModel card) {
                return card == null ? "" : card.nameProperty().get();
            }
            @Override public GpuCardViewModel fromString(String text) { return null; }
        });
        gpuSelector.valueProperty().addListener((obs, previous, next) -> {
            if (next != null) selectedGpuId = next.id();
            selectGpuHistory(next);
        });
        restoreGpuSelection();
    }

    private void restoreGpuSelection() {
        if (gpuSelector == null) return;
        GpuCardViewModel target = dashboardViewModel.gpuCards().stream()
                .filter(card -> selectedGpuId != null && card.id().equals(selectedGpuId))
                .findFirst().orElse(null);
        if (target == null && selectedGpuId == null && !dashboardViewModel.gpuCards().isEmpty()) {
            target = dashboardViewModel.gpuCards().getFirst();
        }
        if (target == null) {
            gpuSelector.getSelectionModel().clearSelection();
            selectGpuHistory(null);
        } else {
            gpuSelector.getSelectionModel().select(target);
            selectGpuHistory(target);
        }
    }

    private void selectGpuHistory(GpuCardViewModel next) {
        if (selectedGpu == next) return;
        if (selectedGpu != null) {
            selectedGpu.temperatureHistory().points().removeListener(selectedTempListener);
            selectedGpu.usageHistory().points().removeListener(selectedUsageListener);
        }
        selectedGpu = next;
        if (next != null) {
            next.temperatureHistory().points().addListener(selectedTempListener);
            next.usageHistory().points().addListener(selectedUsageListener);
        }
        renderChart(gpuTempChart, next == null ? null : next.temperatureHistory());
        renderChart(gpuUsageChart, next == null ? null : next.usageHistory());
    }

    private static void watchHistory(LineChart<Number, Number> chart, MetricHistory history) {
        history.points().addListener((ListChangeListener<MetricHistory.Point>) change -> renderChart(chart, history));
        renderChart(chart, history);
    }

    /** Cada tramo válido es una serie separada: JavaFX no une puntos a través de N/D. */
    private static void renderChart(LineChart<Number, Number> chart, MetricHistory history) {
        if (chart == null) return;
        List<XYChart.Series<Number, Number>> series = new ArrayList<>();
        if (history != null) {
            for (List<MetricHistory.Point> segment : history.validSegments()) {
                XYChart.Series<Number, Number> line = new XYChart.Series<>();
                for (MetricHistory.Point point : segment) {
                    line.getData().add(new XYChart.Data<>(point.hardwareSequence(), point.value().orElseThrow()));
                }
                series.add(line);
            }
        }
        chart.getData().setAll(series);
    }

    private void configureAlerts() {
        alertsHelpButton.setOnAction(event -> showAlertsHelp());
        alertList.setItems(dashboardViewModel.alerts());
        alertList.setPlaceholder(new Label("Sin alertas activas"));
        alertList.setCellFactory(list -> new ListCell<>() {
            private final Region marker = new Region();
            private final Label title = new Label();
            private final Label detail = new Label();
            private final Label time = new Label();
            private final HBox row;
            {
                marker.getStyleClass().add("alert-marker");
                title.getStyleClass().add("alert-title");
                detail.getStyleClass().add("alert-detail");
                time.getStyleClass().add("alert-time");
                VBox text = new VBox(2, title, detail);
                HBox.setHgrow(text, Priority.ALWAYS);
                row = new HBox(12, marker, text, time);
                row.setAlignment(Pos.CENTER_LEFT);
            }
            @Override protected void updateItem(AlertItemViewModel item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                AlertLevel level = item.thermalLevel().orElse(AlertLevel.NONE);
                title.setText(switch (item.kind()) {
                    case THERMAL -> switch (level) {
                        case CRITICAL -> "Temperatura crítica";
                        case WARNING -> "Advertencia térmica";
                        case NONE -> "Aviso térmico";
                    };
                    case MEMORY_LEAK -> "Posible fuga de memoria";
                    case HUNG_PROCESS -> "Ventana sin respuesta";
                });
                detail.setText(item.source() + ": " + item.message());
                time.setText(ALERT_TIME.format(item.timestamp().atZone(ZoneId.systemDefault())));
                marker.getStyleClass().removeAll("alert-critical", "alert-warning");
                marker.getStyleClass().add(level == AlertLevel.CRITICAL ? "alert-critical" : "alert-warning");
                setGraphic(row);
            }
        });
        dashboardViewModel.alerts().addListener((ListChangeListener<AlertItemViewModel>) change -> updateAlertSummary());
        updateAlertSummary();
    }

    private void showAlertsHelp() {
        Alert help = new Alert(Alert.AlertType.INFORMATION);
        help.setTitle("Ayuda sobre alertas");
        help.setHeaderText("¿Para qué sirve esta ventana?");
        help.setContentText("Aquí aparecen avisos cuando la CPU o una GPU se calientan demasiado, "
                + "cuando un programa podría estar consumiendo cada vez más memoria, o cuando su ventana "
                + "deja de responder. Un aviso sirve para que revises lo que ocurre; no siempre indica una avería. "
                + "MACE no cierra programas automáticamente. Si decides cerrar uno, hazlo desde Procesos "
                + "y confirma la acción.");
        help.showAndWait();
    }

    private void configureBlackbox() {
        blackboxExplorerBox.getChildren().add(new BlackboxHistoryPane(blackboxHistory));
        blackboxHelpButton.setOnAction(event -> showBlackboxHelp());
    }

    private void showBlackboxHelp() {
        Alert help = new Alert(Alert.AlertType.INFORMATION);
        help.setTitle("Ayuda sobre la Caja Negra");
        help.setHeaderText("¿Para qué sirve la Caja Negra?");
        help.setContentText("La Caja Negra guarda un historial de lecturas del equipo, procesos, avisos y "
                + "acciones realizadas en MACE. Sirve para revisar qué ocurrió antes, incluso después de "
                + "cerrar el programa. Cada archivo reúne datos de un período de uso. Si ves 'huecos' o "
                + "'perdidos', significa que faltan algunos registros. Consultar esta ventana no cambia "
                + "los datos ni cierra programas.");
        help.showAndWait();
    }

    private void updateAlertSummary() {
        int count = dashboardViewModel.alerts().size();
        alertSummaryLabel.setText(count == 0 ? "Sin alertas activas"
                : count == 1 ? "1 alerta activa" : count + " alertas activas");
        navAlerts.setText(count == 0 ? "Alertas" : "Alertas (" + count + ")");
    }

    private void configureProcesses() {
        procesosViewModel = new ProcessTableViewModel(dashboardViewModel.getProcesses());
        procPidColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleLongProperty(data.getValue().pid()));
        procNombreColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().name()));
        procRutaColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().fullPath()));
        procMemoriaColumn.setCellValueFactory(data ->
                new javafx.beans.property.SimpleDoubleProperty(data.getValue().workingSetMb()));
        procMemoriaColumn.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(Number value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : Double.isFinite(value.doubleValue())
                        ? String.format(Locale.ROOT, "%.1f MiB", value.doubleValue()) : "N/D");
            }
        });
        procResponseColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(responseText(data.getValue())));
        dashboardViewModel.responsivenessProperty().addListener((obs, previous, next) -> tablaProcesos.refresh());
        procAccionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button terminateButton = new Button("Finalizar Proceso");
            {
                terminateButton.getStyleClass().add("danger-button");
                terminateButton.setOnAction(event -> {
                    ProcessRow row = getTableRow() == null ? null : getTableRow().getItem();
                    if (row != null) procesosViewModel.requestTerminate(row);
                });
            }
            @Override protected void updateItem(Void value, boolean empty) {
                super.updateItem(value, empty);
                setGraphic(empty ? null : terminateButton);
            }
        });
        searchProcesos.textProperty().addListener((obs, previous, next) -> {
            procesosViewModel.searchTextProperty().set(next);
            restoreProcessSelectionLater();
        });
        tablaProcesos.setItems(procesosViewModel.getSortedProcesses());
        procesosViewModel.getSortedProcesses().comparatorProperty().bind(tablaProcesos.comparatorProperty());
        tablaProcesos.setOnMouseClicked(event -> rememberExplicitSelection());
        tablaProcesos.setOnKeyReleased(event -> rememberExplicitSelection());
        procesosViewModel.setOnTerminateRequested(this::confirmAndTerminate);

        dashboardViewModel.getProcesses().addListener((ListChangeListener<ProcessRow>) change -> {
            refreshProcessSummary();
            restoreProcessSelectionLater();
        });
        dashboardViewModel.processInventoryAvailableProperty().addListener((obs, previous, available) ->
                updateInventoryStatus());
        dashboardViewModel.monitoringSequenceProperty().addListener((obs, previous, next) ->
                updateInventoryStatus());
        refreshProcessSummary();
        updateInventoryStatus();
    }

    private String responseText(ProcessRow row) {
        ResponsivenessResult result = dashboardViewModel.responsivenessProperty().get().get(row.identity());
        if (result == null) return "Sin consultar";
        if (result.isHung()) {
            return result.outcome().label() + " (" + result.windowsHung() + "/" + result.windowsExamined() + ")";
        }
        return result.outcome().label() + (result.win32Error() == 0 ? ""
                : " (Win32 " + Integer.toUnsignedString(result.win32Error()) + ")");
    }

    private void rememberExplicitSelection() {
        ProcessRow row = tablaProcesos.getSelectionModel().getSelectedItem();
        if (row != null) procesosViewModel.rememberSelection(row);
    }

    private void restoreProcessSelectionLater() {
        Platform.runLater(() -> {
            ProcessRow row = procesosViewModel.selectedVisibleRow().orElse(null);
            if (row == null) {
                tablaProcesos.getSelectionModel().clearSelection();
            } else {
                tablaProcesos.getSelectionModel().select(row);
            }
        });
    }

    private void updateInventoryStatus() {
        if (dashboardViewModel.monitoringSequenceProperty().get() == 0) {
            inventoryStatusLabel.setText("Esperando inventario");
        } else if (dashboardViewModel.processInventoryAvailableProperty().get()) {
            inventoryStatusLabel.setText("Inventario actualizado");
        } else {
            inventoryStatusLabel.setText("Inventario N/D; se muestran los últimos procesos conocidos");
        }
    }

    private void refreshProcessSummary() {
        List<ProcessRow> rows = List.copyOf(dashboardViewModel.getProcesses());
        memoryPieChart.getData().setAll(ProcessMemorySummary.topSlices(rows, PIE_PROCESS_LIMIT).stream()
                .map(slice -> new PieChart.Data(slice.label(), slice.mebibytes())).toList());
        ramTotalLabel.setText(String.format(Locale.ROOT, "%.0f MiB", ProcessMemorySummary.totalListedMebibytes(rows)));
        ramCountLabel.setText(String.valueOf(rows.size()));
    }

    /** La identidad de la fila queda capturada antes del diálogo modal, incluso si la tabla cambia. */
    private void confirmAndTerminate(ProcessRow row) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar finalización");
        confirm.setHeaderText("¿Finalizar el proceso \"" + row.name() + "\" (PID " + row.pid() + ")?");
        confirm.setContentText("Esta acción no se puede deshacer.");
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                TerminationResult result = dashboardViewModel.terminateProcess(row);
                if (result.status() != TerminationStatus.SUCCESS) showTerminationError(row, result);
            }
        });
    }

    private void showTerminationError(ProcessRow row, TerminationResult result) {
        TerminationStatus status = result.status();
        Alert error = new Alert(status.requiresRefresh() ? Alert.AlertType.INFORMATION : Alert.AlertType.ERROR);
        error.setTitle("No se pudo finalizar el proceso");
        error.setHeaderText(row.name() + " (PID " + row.pid() + ")");
        String message = switch (status) {
            case REJECTED_SYSTEM_PROCESS -> "MACE bloqueó la operación porque es un proceso del sistema o el propio MACE.";
            case REJECTED_PROTECTED_PROCESS -> "La DLL protegió este proceso; no se intentará cerrarlo por PID.";
            case ACCESS_DENIED -> "Windows denegó el acceso. Puede requerirse ejecutar MACE como administrador.";
            case PROCESS_EXITED -> "El proceso ya terminó. La lista se actualizará.";
            case PID_REUSED -> "El PID ahora pertenece a otro proceso. La lista se actualizará sin reintentar.";
            case IDENTITY_REQUIRED -> "La fila no conserva la identidad completa; actualiza la lista.";
            case FAILED -> "Windows no pudo completar la operación.";
            case SUCCESS -> "El proceso se finalizó.";
        };
        if (result.win32Error() != 0) {
            message += " Código Win32: " + Integer.toUnsignedString(result.win32Error()) + ".";
        }
        error.setContentText(message);
        error.showAndWait();
    }

    /** «Datos reales · DLL 1.5.0 (ABI 1.5)» se muestra como título y detalle en el lateral. */
    private void bindDataSource() {
        var description = dashboardViewModel.dataSourceDescriptionProperty();
        dataSourceLabel.textProperty().bind(description.map(text -> {
            int separator = text.indexOf(SOURCE_SEPARATOR);
            return separator < 0 ? text : text.substring(0, separator);
        }));
        dataSourceDetailLabel.textProperty().bind(description.map(text -> {
            int separator = text.indexOf(SOURCE_SEPARATOR);
            if (separator < 0) return "";
            String detail = text.substring(separator + SOURCE_SEPARATOR.length());
            return text.startsWith("Datos simulados") ? "Escenario " + detail : detail;
        }));
        description.addListener((obs, previous, next) -> markDataSource(next));
        markDataSource(description.get());
    }

    private void markDataSource(String description) {
        boolean simulated = description != null && description.startsWith("Datos simulados");
        sourceChip.getStyleClass().removeAll("source-real", "source-simulated");
        sourceChip.getStyleClass().add(simulated ? "source-simulated" : "source-real");
    }

    private void bindBlackbox() {
        bindDataSource();
        blackboxStatusLabel.textProperty().bind(dashboardViewModel.blackboxStatusProperty());
        blackboxCountsLabel.textProperty().bind(dashboardViewModel.blackboxCountsProperty());
        blackboxLocationLabel.textProperty().bind(dashboardViewModel.blackboxLocationProperty());
    }

    public void close() {
        if (criticalPulse != null) criticalPulse.stop();
        if (hudPane != null) hudPane.close();
        blackboxHistory.close();
        gpuCardsById.values().forEach(GpuCard::close);
        metricCards.forEach(MetricCard::close);
        for (AutoCloseable gauge : gauges) {
            try {
                gauge.close();
            } catch (Exception ignored) {
                // Solo quitan listeners y animaciones; no hay nada más que liberar.
            }
        }
    }
}
