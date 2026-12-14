package com.lefroel.HRMS;

import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVWriter;
import com.opencsv.exceptions.CsvException;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.StandardChartTheme;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.renderer.xy.XYSplineRenderer;
import org.jfree.chart.ui.ApplicationFrame;
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.data.xy.XYDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

import java.io.IOException;
import com.lefroel.HRMS.util.*;

import javax.swing.Timer;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URISyntaxException;
import java.util.List;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.lefroel.HRMS.SettingsHandler.inputSeparator;
import static com.lefroel.HRMS.SettingsHandler.outputSeparator;
import static com.lefroel.HRMS.SettingsHandler.startTiming;
import static com.lefroel.HRMS.SettingsHandler.scanDelay;
import static com.lefroel.HRMS.SettingsHandler.ppm;
import static com.lefroel.HRMS.SettingsHandler.intensityThreshold;
import static com.lefroel.HRMS.SettingsHandler.favouriteMasses;

public class HRMSCalcFrame extends ApplicationFrame {
    private static String dataFileLocation = "";
    private static final Choice massChoice = new Choice();
    private static int minIntensity = 50000; // default values of parameters
    private static int maxIntensity = 10000000;
    private static double minCorrelation = 0.9;
    private static double maxCorrelation = 1.0;
    private static double minRatio = 0.5;
    private static double maxRatio = 1.0;
    private static double minSharpChange = 0.5;
    private static double maxSharpChange = 1.0;
    private static JButton funnelButton;
    private static Integer experimentNumber = 0;
    private static final HashMap<Double, ArrayList<Double>> massToIntensityMap = new HashMap<>(); // mass to its Intensities during all spectres
    private static final HashMap<Double, Double> massToDeviation = new HashMap<>(); // mass to its SD
    private static final XYSeries chart_data = new XYSeries("M/z track");
    private static final HashMap<Double, List<Double>> chartDataMap = new HashMap<>(); // mass to its Intensities during tests

    public HRMSCalcFrame(String title) {
        super(title);

        XYSplineRenderer r = new XYSplineRenderer(8);
        XYDataset chart_dataset = new XYSeriesCollection(chart_data);
        XYPlot xyplot = new XYPlot(chart_dataset, new NumberAxis("Time, min"), new NumberAxis("Intensity"), r);
        JFreeChart chart = new JFreeChart(xyplot);
        chart.setTitle("Ion track");
        StandardChartTheme theme = new StandardChartTheme(chart.toString());

        theme.setTitlePaint(Color.decode( "#4572a7"));
        theme.setRangeGridlinePaint(Color.decode("#C0C0C0"));
        theme.setPlotBackgroundPaint(Color.WHITE);
        theme.setChartBackgroundPaint(Color.WHITE);
        theme.setGridBandPaint(Color.red);
        theme.setAxisOffset(new RectangleInsets(0,0,0,0) );
        theme.setBarPainter(new StandardBarPainter());
        theme.setAxisLabelPaint(Color.decode("#666666"));
        theme.apply(chart);

        ChartPanel chartPanel = new ChartPanel(chart, false);
        chartPanel.setFillZoomRectangle(true);
        chartPanel.setMouseWheelEnabled(true);
        chartPanel.setPreferredSize(new Dimension(800, 600));
        setContentPane(chartPanel);
    }

    public static double round(double value, int places) {
        if (places < 0) throw new IllegalArgumentException();

        BigDecimal bd = BigDecimal.valueOf(value);
        bd = bd.setScale(places, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }
    private static Double commaStringToDouble(String stringDouble) {
        return Double.parseDouble(stringDouble.replaceAll(",", "."));
    }

    private static Double roundDouble(double value, int places) {
        if (places < 0) throw new IllegalArgumentException();
        BigDecimal bd = BigDecimal.valueOf(value);
        bd = bd.setScale(places, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }

    private static String processOutputValues(Double value) { // make readable string independent of locale
        if (outputSeparator.equals(","))
            return String.format("%.4f", value).replaceAll(",", ".");
        else if (outputSeparator.equals(";"))
            return String.format("%.4f", value);
        return null;
    }
    private static double calculateStandardDeviation(List<Double> data) {
        if (data == null || data.isEmpty() || data.size() == 1) {
            return 0d;
        }
        // Step 1: Calculate the mean (average) of the data
        double sum = 0.0;
        for (double value : data) {
            sum += value;
        }
        double mean = sum / data.size();
        // Step 2: Calculate the sum of squared differences from the mean
        double squaredDifferenceSum = 0.0;
        for (double value : data) {
            squaredDifferenceSum += Math.pow(value - mean, 2);
        }
        // Step 3: Calculate the variance (average of squared differences)
        // Step 4: Calculate the standard deviation (square root of variance)
        return Math.sqrt(squaredDifferenceSum / (data.size() - 1))*10000; //*10000 for meaningful numbers
    }

    private static void setupWindow() {
        HRMSCalcFrame app = new HRMSCalcFrame("HRMS Analyser");
        app.setLayout(new BorderLayout());
        app.setBounds(100, 100, 800, 600);

        Panel southPanel = new Panel();
        southPanel.setLayout(new GridLayout(1,3));

        Label fileLocationLabel = new Label();
        fileLocationLabel.setText("Your file: ");
        southPanel.add(fileLocationLabel);

        Label stateLabel = new Label();
        stateLabel.setText("Current state: Idle");
        southPanel.add(stateLabel);

        massChoice.addItemListener(e -> updateChart());
        southPanel.add(massChoice);

        app.add(southPanel, BorderLayout.SOUTH);

        Panel northPanel = new Panel();

        ImageIcon favouritesIcon = new ImageIcon(Objects.requireNonNull(HRMSCalcFrame.class.getResource("/icons/favourites.png")));
        JButton favouritesButton = new JButton(favouritesIcon);
        favouritesButton.setFocusPainted(false);
        favouritesButton.setToolTipText("Favourite m/z values"); // Changed tooltip
        favouritesButton.addActionListener(_ -> {
            FavouritesDialog favouritesDialog = new FavouritesDialog(app);
            favouritesDialog.setVisible(true);

            // Access the pool contents after the dialog closes
            List<Double> finalPool = favouritesDialog.getCardValues();
            if (finalPool != null) {
                favouriteMasses = finalPool;
                SettingsHandler.saveFavouriteMassesToPreferences();
            }
        });
        northPanel.add(favouritesButton);

        ImageIcon settingsIcon = new ImageIcon(Objects.requireNonNull(HRMSCalcFrame.class.getResource("/icons/settings.png")));
        JButton settingsButton = new JButton(settingsIcon);
        settingsButton.setFocusPainted(false);
        settingsButton.setToolTipText("Settings");
        settingsButton.addActionListener(_ -> {
            SettingsDialog sd;
            try {
                sd = new SettingsDialog(app);
                sd.setModal(true);
                sd.setVisible(true);
            } catch (URISyntaxException | IOException ex) {
                throw new RuntimeException(ex);
            }
        });
        northPanel.add(settingsButton);

        ImageIcon funnelIcon = new ImageIcon(Objects.requireNonNull(HRMSCalcFrame.class.getResource("/icons/funnel_no.png")));
        funnelButton = new JButton(funnelIcon);
        funnelButton.setFocusPainted(false);
        funnelButton.setToolTipText("Make new funnel");
        funnelButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                SwingWorker<String, Void> worker = new SwingWorker<>() {

                    private boolean isInArray(Double value, List<Double> array) { // is double value in array within ppm
                        for (Double number : array) {
                            if (Math.abs(number - value) < value * ppm / 1000000) return true;
                        }
                        return false;
                    }

                    private Double correlationCoef(List<Double> a, List<Double> b) { // count abs value of correlation between a and b
                        if (a.isEmpty() || b.isEmpty()) return -1d;

                        Double averageA = 0d;
                        for (Double num : a) {
                            averageA += num;
                        }
                        averageA /= a.size();
                        if (averageA < 0.00001) return 0d;

                        Double averageB = 0d;
                        for (Double num : b) {
                            averageB += num;
                        }
                        averageB /= b.size();
                        if (averageB < 0.00001) return 0d;

                        double sum1 = 0d;
                        double sum2 = 0d;
                        double sum3 = 0d;

                        for (int i = 0; i < a.size(); i++) {
                            sum1 += (a.get(i) - averageA) * (b.get(i) - averageB);
                            sum2 += Math.pow((a.get(i) - averageA), 2);
                            sum3 += Math.pow((b.get(i) - averageB), 2);
                        }
                        double ans =  Math.abs(sum1 / Math.sqrt(sum2 * sum3));
                        return Math.min(ans, 1d);
                    }

                    private HashMap<Double, Double[]> calculateMassParameters(ArrayList<Integer> indexes, ArrayList<Double> timings) {
                        HashMap<Double, Double[]> massToParameters = new HashMap<>();
                        for (Double mass : massToIntensityMap.keySet()) { // cycle to calculate all parameters
                            ArrayList<Double> intensities = massToIntensityMap.get(mass); // list for temporary storage of intensities of current mass

                            double minRatio = 1 - (Collections.min(intensities) / Collections.max(intensities)); // minimal beginning to end intensity ratio
                            double maxCorrCoef = 0d; // maximal correlation coefficient from time to intensity
                            for (int i = 0; i < indexes.size(); i++) {
                                for (int j = i + 1; j < indexes.size(); j++) {
                                    Double tempCorrCoef = correlationCoef(intensities.subList(indexes.get(i), indexes.get(j) + 1),
                                            timings.subList(indexes.get(i), indexes.get(j) + 1)); // j+1 because sublist is exclusive
                                    if (tempCorrCoef.isNaN()) tempCorrCoef = 0d;
                                    maxCorrCoef = Math.max(tempCorrCoef, maxCorrCoef);
                                }
                            }

                            double maxIntensity = 0d;
                            for (Double intensity : intensities) maxIntensity = Math.max(maxIntensity, intensity);

                            double maxSharpChange = Math.max((Math.abs(intensities.get(0) - intensities.get(1)) / maxIntensity),
                                    Math.abs(intensities.get(0) - intensities.get(2)) / maxIntensity);
                            maxSharpChange = Math.max(maxSharpChange,
                                    Math.abs(intensities.get(0) - intensities.get(3)) / maxIntensity);

                            massToParameters.put(mass, new Double[]{maxIntensity, maxCorrCoef, minRatio, maxSharpChange});
                        }
                        return massToParameters;
                    }

                    private void makeSelectedOutput(HashMap<Double, Double[]> massToParameters) {
                        File dataFile = null;
                        try {
                            dataFile = new File(dataFileLocation);
                        } catch (Exception e) {
                            EventQueue.invokeLater(() -> {
                                stateLabel.setForeground(Color.RED);
                                stateLabel.setText("Wrong file location:" + dataFileLocation);
                                Timer timer = new Timer(5000, _ -> {
                                    stateLabel.setText("Current state: Idle");
                                    stateLabel.setForeground(Color.BLACK);
                                });
                                timer.start();
                            });
                        } // getting file path at location stated in fileLocationLabel
                        EventQueue.invokeLater(() -> stateLabel.setText("Current state: Outputting..."));
                        try { // output to a file
                            int numberOfColumnsBeforeTracks = 6;
                            String[] header = new String[(experimentNumber + 1) / 2 + numberOfColumnsBeforeTracks]; // counting number of iterations for writing a header
                            header[0] = "Mass";
                            header[1] = "Mass SD";
                            header[2] = "Max Intensity";
                            header[3] = "Max Correlation Coefficient";
                            header[4] = "Min Ratio";
                            header[5] = "Early Change";
                            for (int i = 0; i < (experimentNumber + 1) / 2; i++)
                                header[i + numberOfColumnsBeforeTracks] = roundDouble(startTiming + scanDelay * i, 1) + "min";

                            chartDataMap.clear();
                            massChoice.removeAll();

                            // variable to contain m/z with parameters within the boundaries set by user
                            List<String[]> selectedOutput = new ArrayList<>();
                            List<String> selectedMassesForChoice = new ArrayList<>();

                            int counter = 0;
                            for (Double mass : massToIntensityMap.keySet()) { // build output lines
                                String niceMass = processOutputValues(mass);
                                if (counter++ > 100) {
                                    EventQueue.invokeLater(() -> stateLabel.setText("Outputting mass: " + niceMass));
                                    counter = 0;
                                }
                                // get intensities for each mass and transform them in nice strings (suitable for current locale)
                                List<String> tempList = massToIntensityMap.get(mass).stream().map(HRMSCalcFrame::processOutputValues).collect(Collectors.toList());
                                chartDataMap.put(commaStringToDouble(niceMass), tempList.stream().map(HRMSCalcFrame::commaStringToDouble).toList());

                                Double maximumIntensity = massToParameters.get(mass)[0]; // get intensity group
                                Double maxCorrCoef = massToParameters.get(mass)[1]; // get maxCorrCoef
                                Double minimumRatio = massToParameters.get(mass)[2]; // get minRatio
                                Double sharpChange = massToParameters.get(mass)[3]; // get sharpChange
                                Double massSD = massToDeviation.get(mass);
                                tempList.add(0, niceMass); // insert mass at index 0 of the line
                                tempList.add(1, massSD >= 0.00005 ? processOutputValues(massSD) : "0"); // insert mass SD at index 4 of the line
                                tempList.add(2, processOutputValues(maximumIntensity));
                                tempList.add(3, processOutputValues(maxCorrCoef)); // insert maxCorrCoef at index 3 of the line
                                tempList.add(4, processOutputValues(minimumRatio)); // insert minRatio at index 4 of the line
                                tempList.add(5, processOutputValues(sharpChange)); // insert sharpChange at index 5 of the line

                                String[] line = new String[tempList.size()]; // transform List<> to String[]
                                line = tempList.toArray(line);

                                if (((maximumIntensity >= minIntensity) && (maximumIntensity <= maxIntensity) &&
                                        (((sharpChange >= minSharpChange) && (sharpChange <= maxSharpChange)) ||
                                        ((maxCorrCoef >= minCorrelation) && (maxCorrCoef <= maxCorrelation) &&
                                        (minimumRatio >= minRatio) && (minimumRatio <= maxRatio)))) || (isInArray(mass, favouriteMasses))) {
                                    selectedOutput.add(line);
                                    selectedMassesForChoice.add(niceMass);
                                }
//                                if (isInArray(mass, chosenMasses)) {
//                                    System.out.println(minIntensity + " " + maximumIntensity + " " + maxIntensity);
//                                    System.out.println(minCorrelation + " " + maxCorrCoef + " " + maxCorrelation);
//                                    System.out.println(minRatio + " " + minimumRatio + " " + maxRatio);
//                                }
                            }

                            selectedMassesForChoice.sort(Comparator.comparing(HRMSCalcFrame::commaStringToDouble));

                            if (selectedMassesForChoice.size() < 1000) {
                                for (String mass : selectedMassesForChoice) massChoice.add(mass); // watch out for lag
                                JOptionPane.showMessageDialog(app, "m/z values selected through funnel: " + selectedOutput.size(), "Result", JOptionPane.INFORMATION_MESSAGE);
                            }
                            else {
                                JOptionPane.showMessageDialog(app, "m/z values selected through funnel: " + selectedOutput.size() + "\ngraphs disabled: too many ions", "Result", JOptionPane.INFORMATION_MESSAGE);
                            }



                            // selected output
                            FileWriter selectedOutputFile = new FileWriter(dataFile.getParent() + "/selected_output.csv");
                            CSVWriter writerOfSelected = new CSVWriter(selectedOutputFile,
                                    outputSeparator.charAt(0),
                                    CSVWriter.NO_QUOTE_CHARACTER,
                                    CSVWriter.DEFAULT_ESCAPE_CHARACTER,
                                    CSVWriter.DEFAULT_LINE_END);

                            writerOfSelected.writeNext(header);
                            selectedOutput.sort(Comparator.comparing(_line -> commaStringToDouble(_line[0]))); // sort by masses (located at 0)
                            writerOfSelected.writeAll(selectedOutput);
                            writerOfSelected.close();
                            selectedOutputFile.close();



                        } catch (FileNotFoundException e) {
                            e.printStackTrace();
                            EventQueue.invokeLater(() -> {
                                stateLabel.setForeground(Color.RED);
                                stateLabel.setText("Output file open, can't write");
                                Timer timer = new Timer(5000, _ -> {
                                    stateLabel.setText("Current state: Idle");
                                    stateLabel.setForeground(Color.BLACK);
                                });
                                timer.start();
                            });
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    @Override
                    protected String doInBackground() { // make funnel
                        if (massToIntensityMap.isEmpty()) {
                            JOptionPane.showMessageDialog(app, "No data to funnel", "Error", JOptionPane.ERROR_MESSAGE);
                            return null;
                        }
                        CalcParameterDialog parameterDialog = new CalcParameterDialog(app,
                                minIntensity, maxIntensity, minCorrelation, maxCorrelation,
                                minRatio, maxRatio, minSharpChange, maxSharpChange);
                        parameterDialog.setVisible(true);
                        if (parameterDialog.isConfirmed()) {
                            minIntensity = parameterDialog.getMinIntensity();
                            maxIntensity = parameterDialog.getMaxIntensity();
                            minCorrelation = parameterDialog.getMinCorr();
                            maxCorrelation = parameterDialog.getMaxCorr();
                            minRatio = parameterDialog.getMinRatio();
                            maxRatio = parameterDialog.getMaxRatio();
                            minSharpChange = parameterDialog.getMinSharpChange();
                            maxSharpChange = parameterDialog.getMaxSharpChange();
                        } else {
                            EventQueue.invokeLater(() -> {
                                stateLabel.setForeground(new Color(6, 50, 255));
                                stateLabel.setText("Funnel canceled");
                                Timer timer = new Timer(3000, _ -> {
                                    stateLabel.setText("Current state: Idle");
                                    stateLabel.setForeground(Color.BLACK);
                                });
                                timer.start();
                            });
                            return null;
                        }
                        if (massToIntensityMap.size() < 3) { // useless failsafe
                            EventQueue.invokeLater(() -> {
                                stateLabel.setForeground(Color.BLUE);
                                stateLabel.setText("Less than 3 masses, can't analyse.");
                                Timer timer = new Timer(5000, _ -> {
                                    stateLabel.setText("Current state: Idle");
                                    stateLabel.setForeground(Color.BLACK);
                                });
                                timer.start();
                            });
                            return null;
                        } else {
                            EventQueue.invokeLater(() -> stateLabel.setText("Current state: Analysing..."));

                            HashMap<Double, Double[]> massToParameters; // mass to its maxIntensity, maxDetermCoef, minRatio in that order

                            ArrayList<Double> random_intensities = new ArrayList<>();
                            for (Double mass : massToIntensityMap.keySet()) {
                                random_intensities = massToIntensityMap.get(mass);
                                break;
                            }
                            int experimentLength = random_intensities.size();

                            ArrayList<Double> timings = new ArrayList<>(); // array with timings of spectres to count corr coef
                            for (double i = startTiming; timings.size() < experimentLength; i += scanDelay)
                                timings.add(i);

                             // generate indexes
                            ArrayList<HashMap<Double, Double[]>> mapList = new ArrayList<>();
                            // for every way of dividing tracks into 2, 3, 4 parts
                            for (int points = 1; points < 4; points++) { // points in the middle of a track, excluding first and last
                                ArrayList<Integer> indexes = new ArrayList<>();
                                for (int i = 0; i < points + 1; i++) {
                                    indexes.add(experimentLength / (points + 1) * i);
                                }
                                indexes.add(experimentLength - 1);
                                massToParameters = calculateMassParameters(indexes, timings);
                                mapList.add(massToParameters);
                            }
                            // merge and keep the bigger value
                            HashMap<Double, Double[]> outputMap = new HashMap<>(mapList.getFirst());
                            for (int j = 1; j < mapList.size(); j++) {
                                mapList.get(j).forEach((key, newValues) ->
                                        outputMap.merge(key, newValues, (oldArray, newArray) -> {
                                            Double[] mergedArray = new Double[oldArray.length];
                                            for (int i = 0; i < oldArray.length; i++) {
                                                mergedArray[i] = Math.max(oldArray[i], newArray[i]); // Keep the larger value
                                            }
                                            return mergedArray;
                                        })); // end of merging
                            }
                            makeSelectedOutput(outputMap);

                        }
                        updateChart();
                        return "";
                    }
                };
                worker.execute();
            }
        });
        northPanel.add(funnelButton);

        ImageIcon fileIcon = new ImageIcon(Objects.requireNonNull(HRMSCalcFrame.class.getResource("/icons/file.png")));
        JButton fileButton = new JButton(fileIcon);
        fileButton.setFocusPainted(false);
        fileButton.setToolTipText("Choose .csv file");
        fileButton.addActionListener(_ -> {
            FileDialog fileDialog = new FileDialog(app, "Select your .csv file");
            fileDialog.setMode(FileDialog.LOAD);
            fileDialog.setFile("*.csv");
            fileDialog.setModal(true);
            fileDialog.setVisible(true);

            String file = fileDialog.getFile();
            String folder = fileDialog.getDirectory();

            if (file != null) {
                fileLocationLabel.setText("Your file: " + file);
                dataFileLocation = folder+file;
            } else {
                System.out.println("Selection cancelled");
            }
        });
        northPanel.add(fileButton);

        ImageIcon mergeFilesIcon = new ImageIcon(Objects.requireNonNull(HRMSCalcFrame.class.getResource("/icons/file_merge.png")));
        JButton mergeFilesButton = new JButton(mergeFilesIcon);
        mergeFilesButton.setFocusPainted(false);
        mergeFilesButton.setToolTipText("Merge Output files");
        mergeFilesButton.addActionListener(_ -> {
            MultiFileSelectionDialog dialog = new MultiFileSelectionDialog(app);
            dialog.setVisible(true);

            List<List<String>> inputList = new ArrayList<>();
            if (dialog.isConfirmed()) {
                List<File> selectedFiles = dialog.getSelectedFiles();
                String parentFolder = selectedFiles.getFirst().getParent();

                for (File file : selectedFiles) { // read each selected file
                    CSVReader reader;

                    try {
                        reader = new CSVReaderBuilder(new FileReader(file)).withCSVParser(new CSVParserBuilder()
                                                                                    .withSeparator(inputSeparator.charAt(0)).build()).build();
                    } catch (FileNotFoundException e) {
                        EventQueue.invokeLater(() -> {
                            stateLabel.setForeground(Color.RED);
                            stateLabel.setText("Wrong file location:" + file);
                            Timer timer = new Timer(5000, _ -> {
                                stateLabel.setText("Current state: Idle");
                                stateLabel.setForeground(Color.BLACK);
                            });
                            timer.start();
                        });
                        continue;
                    }

                    try {
                        List<String[]> readList = reader.readAll();
                        readList.removeFirst(); // remove header
                        List<List<String>> tempList = new ArrayList<>();
                        for (String[] line : readList) {
                            tempList.add(new ArrayList<>(Arrays.asList(line[0], line[1], line[2], line[3], line[4], file.getName())));
                        }

                        inputList = Stream.concat(inputList.stream(), tempList.stream()).collect(Collectors.toList()); // add new read data to inputList
                    } catch (IOException | CsvException e) {
                        EventQueue.invokeLater(() -> {
                            stateLabel.setForeground(Color.RED);
                            stateLabel.setText("Can't read file:" + dataFileLocation);
                            Timer timer = new Timer(5000, _ -> {
                                stateLabel.setText("Current state: Idle");
                                stateLabel.setForeground(Color.BLACK);
                            });
                            timer.start();
                        });
                    }
                    try {
                        reader.close();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                }

                inputList.sort(Comparator.comparing(_line -> _line.get(3))); // sort by masses

                Double lastMass = commaStringToDouble(inputList.getFirst().get(3));
                List<List<String>> massCluster = new ArrayList<>(); // contains current mass' lines
                massCluster.add(inputList.getFirst());

                List<String[]> outputList = new ArrayList<>();
                outputList.add(new String[]{"m/z", "Appearance count", "Source files", "m/z SD", "AVG MinRatio", "MinRatio SD", "AVG Correlation", "Correlation SD", "AVG Max Intensity"});

                for (int i = 1; i < inputList.size(); i++) {
                    List<String> line = inputList.get(i);
                    Double currentMass = commaStringToDouble(line.get(3));
                    if ((Math.abs(lastMass - currentMass) < currentMass*ppm/1000000) || (massCluster.isEmpty())) { // if masses are the same within ppm threshold
                        massCluster.add(line);
                        lastMass = currentMass;
                    } else {
                        double massSD = 0d;
                        List<Double> minRatio = new ArrayList<>();
                        double minRatioSD;
                        List<Double> correlation = new ArrayList<>();
                        double correlationSD;
                        List<Double> maxIntensity = new ArrayList<>();
                        String sourceLine = "";
                        for (List<String> massLine : massCluster) {
                            massSD += commaStringToDouble(massLine.get(4));
                            minRatio.add(commaStringToDouble(massLine.get(2)));
                            correlation.add(commaStringToDouble(massLine.get(1)));
                            maxIntensity.add(commaStringToDouble(massLine.get(0)));
                            sourceLine = sourceLine.concat("'" + massLine.get(5)) + "' ";
                        }
                        minRatioSD = calculateStandardDeviation(minRatio);
                        correlationSD = calculateStandardDeviation(correlation);
                        outputList.add(new String[]{processOutputValues(lastMass), Integer.toString(massCluster.size()),
                                sourceLine, processOutputValues(massSD),
                                processOutputValues(minRatio.stream().collect(Collectors.averagingDouble(Double::doubleValue))), processOutputValues(minRatioSD),
                                processOutputValues(correlation.stream().collect(Collectors.averagingDouble(Double::doubleValue))), processOutputValues(correlationSD),
                                processOutputValues(maxIntensity.stream().collect(Collectors.averagingDouble(Double::doubleValue)))});

                        massCluster.clear();
                        massCluster.add(line);
                        lastMass = currentMass;
                    }
                }

                if (!massCluster.isEmpty()) {
                    double massSD = 0d;
                    List<Double> minRatio = new ArrayList<>();
                    double minRatioSD;
                    List<Double> correlation = new ArrayList<>();
                    double correlationSD;
                    List<Double> maxIntensity = new ArrayList<>();
                    List<String> sourceFiles = new ArrayList<>();
                    String sourceLine = "";
                    for (List<String> massLine : massCluster) {
                        massSD += commaStringToDouble(massLine.get(4));
                        minRatio.add(commaStringToDouble(massLine.get(2)));
                        correlation.add(commaStringToDouble(massLine.get(1)));
                        maxIntensity.add(commaStringToDouble(massLine.get(0)));
                        sourceFiles.add("'" + massLine.get(5) + "' ");
                    }
                    sourceFiles.sort(Comparator.comparing(_line -> _line));
                    for (int i = 0; i < sourceFiles.size(); i++) sourceLine = sourceLine.concat(sourceFiles.get(i));
                    minRatioSD = calculateStandardDeviation(minRatio);
                    correlationSD = calculateStandardDeviation(correlation);
                    outputList.add(new String[]{processOutputValues(lastMass), Integer.toString(massCluster.size()),
                            sourceLine, processOutputValues(massSD),
                            processOutputValues(minRatio.stream().collect(Collectors.averagingDouble(Double::doubleValue))), processOutputValues(minRatioSD),
                            processOutputValues(correlation.stream().collect(Collectors.averagingDouble(Double::doubleValue))), processOutputValues(correlationSD),
                            processOutputValues(maxIntensity.stream().collect(Collectors.averagingDouble(Double::doubleValue)))});

                    massCluster.clear();
                }

                try { // output to a file
                    FileWriter outputFile = new FileWriter(parentFolder + "/collected_output.csv");
                    CSVWriter writer = new CSVWriter(outputFile,
                            outputSeparator.charAt(0),
                            CSVWriter.NO_QUOTE_CHARACTER,
                            CSVWriter.DEFAULT_ESCAPE_CHARACTER,
                            CSVWriter.DEFAULT_LINE_END);

                    writer.writeAll(outputList);
                    writer.close();
                    outputFile.close();
                } catch (FileNotFoundException e) {
                    e.printStackTrace();
                    EventQueue.invokeLater(() -> {
                        stateLabel.setForeground(Color.RED);
                        stateLabel.setText("Output file open, can't write");
                        Timer timer = new Timer(5000, _ -> {
                            stateLabel.setText("Current state: Idle");
                            stateLabel.setForeground(Color.BLACK);
                        });
                        timer.start();
                    });
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                outputList.clear();
                inputList.clear();
                JOptionPane.showMessageDialog(app, "Output files successfully compressed", "Result", JOptionPane.INFORMATION_MESSAGE);
            }

        });
        northPanel.add(mergeFilesButton);

        ImageIcon processIcon = new ImageIcon(Objects.requireNonNull(HRMSCalcFrame.class.getResource("/icons/process.png")));
        JButton computeButton = new JButton(processIcon);
        computeButton.setFocusPainted(false);
        computeButton.setToolTipText("Process data");
        computeButton.addActionListener(_ -> {
            SwingWorker<String, Void> worker = new SwingWorker<>() {
                private void makeRawOutput(File dataFile) {
                    EventQueue.invokeLater(() -> stateLabel.setText("Current state: Outputting..."));
                    try { // output to a file
                        FileWriter outputFile = new FileWriter(dataFile.getParent() + "/raw_output.csv");
                        CSVWriter writer = new CSVWriter(outputFile,
                                outputSeparator.charAt(0),
                                CSVWriter.NO_QUOTE_CHARACTER,
                                CSVWriter.DEFAULT_ESCAPE_CHARACTER,
                                CSVWriter.DEFAULT_LINE_END);

                        String[] header = new String[(experimentNumber + 1) / 2 + 2]; // counting number of iterations for writing a header
                        header[0] = "Mass";
                        header[1] = "Mass SD";
                        for (int i = 0; i < (experimentNumber + 1) / 2; i++)
                            header[i + 2] = roundDouble(startTiming + scanDelay * i, 1) + "min";
                        writer.writeNext(header);
                        List<String[]> output = new ArrayList<>(); // variable to contain lines of output

                        int counter = 0;
                        for (Double mass : massToIntensityMap.keySet()) { // build output lines
                            ArrayList<Double> intensities = massToIntensityMap.get(mass);
                            if (Collections.max(intensities) < intensityThreshold) continue; // if max intensity < intensityThreshold, skip this mass
                            String niceMass = processOutputValues(mass);
                            if (counter++ > 100) {
                                EventQueue.invokeLater(() -> stateLabel.setText("Outputting mass: " + niceMass));
                                counter = 0;
                            }
                            // get intensities for each mass and transform them in nice strings (suitable for current locale)
                            List<String> tempList = intensities.stream().map(HRMSCalcFrame::processOutputValues).collect(Collectors.toList());
                            Double massSD = massToDeviation.get(mass);
                            tempList.add(0, niceMass); // insert mass at index 0 of the line
                            tempList.add(1, massSD >= 0.00005 ? processOutputValues(massSD) : "0"); // insert mass SD at index 1 of the line
                            String[] line = new String[tempList.size()]; // transform List<> to String[]
                            line = tempList.toArray(line);
                            output.add(line);
                        }
                        output.sort(Comparator.comparing(_line -> commaStringToDouble(_line[0]))); // sort by masses (located at 0)
                        writer.writeAll(output);
                        writer.close();
                        outputFile.close(); // regular output
                    } catch (FileNotFoundException e) {
                        e.printStackTrace();
                        EventQueue.invokeLater(() -> {
                            stateLabel.setForeground(Color.RED);
                            stateLabel.setText("Output file open, can't write");
                            Timer timer = new Timer(5000, e1 -> {
                                stateLabel.setText("Current state: Idle");
                                stateLabel.setForeground(Color.BLACK);
                            });
                            timer.start();
                        });
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

                private int findStartIndex(List<Double> masses, double lowerBound) {
                    int low = 0;
                    int high = masses.size() - 1;
                    while (low <= high) {
                        int mid = (low + high) / 2;
                        if (masses.get(mid) < lowerBound) {
                            low = mid + 1;
                        } else {
                            high = mid - 1;
                        }
                    }
                    return low;
                }

                private int findEndIndex(List<Double> masses, double upperBound) {
                    int low = 0;
                    int high = masses.size() - 1;
                    while (low <= high) {
                        int mid = (low + high) / 2;
                        if (masses.get(mid) > upperBound) {
                            high = mid - 1;
                        } else {
                            low = mid + 1;
                        }
                    }
                    return high;
                }

                @Override
                protected String doInBackground() throws Exception { // beginning of calculations
                    SettingsHandler.loadSettings(); // update all values from settings.ini or set by default if there is no such file

                    long startTime = System.currentTimeMillis();
                    EventQueue.invokeLater(() -> stateLabel.setText("Current state: Processing..."));

                    File dataFile;
                    try {
                        dataFile = new File(dataFileLocation);
                    } catch (Exception e) {
                        EventQueue.invokeLater(() -> {
                            stateLabel.setForeground(Color.RED);
                            stateLabel.setText("Wrong file location:" + dataFileLocation);
                            Timer timer = new Timer(5000, e1 -> {
                                stateLabel.setText("Current state: Idle");
                                stateLabel.setForeground(Color.BLACK);
                            });
                            timer.start();
                        });
                        return null;
                    } // getting file path at location stated in fileLocationLabel

                    BufferedReader dataFromFile;
                    try {
                        dataFromFile = new BufferedReader(new FileReader(dataFile));
                    } catch (Exception e) {
                        EventQueue.invokeLater(() -> {
                            stateLabel.setForeground(Color.RED);
                            stateLabel.setText("Can't read file:" + dataFileLocation);
                            Timer timer = new Timer(5000, e1 -> {
                                stateLabel.setText("Current state: Idle");
                                stateLabel.setForeground(Color.BLACK);
                            });
                            timer.start();
                        });
                        return null;
                    }
                    // reading file at location stated in dataFile
                    List<List<String>> dataBase = new ArrayList<>(); // list to contain all data from .csv file stored in lines
                    String fileLine = "";
                    while ((fileLine = dataFromFile.readLine()) != null) {
                        if (inputSeparator.equals(","))
                            dataBase.add(Arrays.asList(fileLine.split(","))); // add line to dataBase
                        else if (inputSeparator.equals(";"))
                            dataBase.add(Arrays.asList(fileLine.split(";"))); // add line to dataBase
                    }
                    dataFromFile.close();

                    List<List<Double>> columnDataBase = new ArrayList<>(); // list to contain data in columns, numbers only

                    for (int i = 0; i <= dataBase.getFirst().size(); i += 2) {
                        List<Double> column1 = new ArrayList<>();
                        List<Double> column2 = new ArrayList<>();
                        for (int j = 0; j < dataBase.size(); j++) {
                            try {// get each cell's value
                                Double str1 = commaStringToDouble(dataBase.get(j).get(i));
                                Double str2 = commaStringToDouble(dataBase.get(j).get(i+1));
                                column1.add(str1); // putting together columns of .csv file
                                column2.add(str2);
                            } catch (Exception ignored) {
                            }
                        }
                        if (!column1.isEmpty()) columnDataBase.add(column1);
                        if (!column2.isEmpty()) columnDataBase.add(column2);
                    } // columnDataBase is ready
                    experimentNumber = columnDataBase.size();
                    dataBase.clear(); // no need in keeping it
                    List<Pair<Double, Double>> sortedDataBase = new ArrayList<>(); // new list with sorted pairs of mass + intensity
                    for (int i = 0; i < experimentNumber; i += 2) { // create pairs
                        if (columnDataBase.get(i).isEmpty()) continue;
                        for (int j = 0; j < columnDataBase.get(i).size(); j++) {
                            try {
                                sortedDataBase.add(new Pair<>(columnDataBase.get(i).get(j), columnDataBase.get(i + 1).get(j)));
                            } catch (IndexOutOfBoundsException ex) {
                                System.out.println(ex);
                                System.out.println(i + " " + j);
                                System.out.println(columnDataBase.get(i).size());
                                System.out.println(columnDataBase.get(i+1).size());
                                EventQueue.invokeLater(() -> {
                                    stateLabel.setForeground(Color.RED);
                                    stateLabel.setText("Wrong data format Mass:Intensity");
                                    Timer timer = new Timer(5000, e1 -> {
                                        stateLabel.setText("Current state: Idle");
                                        stateLabel.setForeground(Color.BLACK);
                                    });
                                    timer.start();
                                });
                                return null;
                            }
                        }
                    }
                    sortedDataBase.sort(Comparator.comparing(Pair::getKey)); // sorting pairs by mass

                    EventQueue.invokeLater(() -> stateLabel.setText("Current state: Averaging masses..."));
                    massToDeviation.clear();

                    List<Pair<Double, Double>> finalDataBase = new ArrayList<>(); // new list with deleted repeats
                    List<Pair<Double, Double>> temp = new ArrayList<>(); // temporarily stores pairs for their averaging
                    Double startMass = 0.0;
                    for (int i = 0; i < sortedDataBase.size(); i++) { // putting m/z within PPM together
                        if (i + 1 == sortedDataBase.size()) {
                            temp.add(sortedDataBase.get(i));
                            break;
                        }
                        Pair<Double, Double> a = sortedDataBase.get(i);
                        Pair<Double, Double> b = sortedDataBase.get(i + 1);
                        temp.add(a);
                        if (startMass < 0.0001) startMass = a.getKey();
                        // if we got over 2*ppm from startMass or the difference between 2 masses is too big
//                            if (b.getKey() - startMass >= 2 * ppm / 1000000 * (startMass + startMass * ppm / 1000000) ||
//                                    b.getKey() - a.getKey() >= ppm / 1000000 * b.getKey()) {
                        if (b.getKey() - a.getKey() >= ppm / 1000000 * b.getKey()) {
                            double newIntensity = 0.0;
                            double newMass = 0.0;
                            ArrayList<Double> allMasses = new ArrayList<>();
                            for (Pair<Double, Double> doublePair : temp) {
                                newIntensity += doublePair.getValue();
                                allMasses.add(doublePair.getKey());
                            }
                            for (Pair<Double, Double> doubleDoublePair : temp) {
                                newMass += doubleDoublePair.getKey() * doubleDoublePair.getValue() / newIntensity;
                            }
                            massToDeviation.put(newMass, calculateStandardDeviation(allMasses));
                            allMasses.clear();
                            finalDataBase.add(new Pair<>(newMass, newIntensity)); // add mass with averaging
                            temp.clear();
                            startMass = 0.0;
                        }
                    }

                    if (!temp.isEmpty()) { // add the very last mass
                        double newIntensity = 0.0;
                        double newMass = 0.0;
                        ArrayList<Double> allMasses = new ArrayList<>();
                        for (Pair<Double, Double> doublePair : temp) {
                            newIntensity += doublePair.getValue();
                            newMass += doublePair.getKey() * doublePair.getValue() / newIntensity;
                            allMasses.add(doublePair.getKey());
                        }
                        finalDataBase.add(new Pair<>(newMass, newIntensity));
                        massToDeviation.put(newMass, calculateStandardDeviation(allMasses));
                        temp.clear();
                        allMasses.clear();
                    } // finalDataBase is ready for use
                    sortedDataBase.clear(); // no need in keeping it

                    massToIntensityMap.clear(); // clear tracks for new data

                    //EventQueue.invokeLater(() -> stateLabel.setText("Current state: Scanning through spectres..."));

                    try { //collect all intensities for 1 mass
                        List<Double> intensities = new ArrayList<>(); // list for temporary storage of intensities
                        int counter = 0;
                        for (Pair<Double, Double> pair : finalDataBase) { // for each mass
                            if (counter++ > 50) {
                                EventQueue.invokeLater(() -> stateLabel.setText("Processing mass: " + processOutputValues(pair.getKey())));
                                counter = 0;
                            }
                            for (int i = 0; i < experimentNumber; i += 2) { // iterate trough every column
                                double intensity = 0.0;
                                List<Double> columnMasses = columnDataBase.get(i);
                                List<Double> columnIntensities = columnDataBase.get(i + 1);
                                double targetMass = pair.getKey();
                                double tolerance = targetMass * ppm / 1000000;
                                double lowerBound = targetMass - tolerance;
                                double upperBound = targetMass + tolerance;

                                int startIndex = findStartIndex(columnMasses, lowerBound); // make binary search happen to find mass
                                int endIndex = findEndIndex(columnMasses, upperBound);

                                for (int j = startIndex; j <= endIndex; j++) {
                                    intensity += columnIntensities.get(j);
                                }
                                intensities.add(intensity);
                            }

                            massToIntensityMap.put(pair.getKey(), new ArrayList<>(intensities));
                            intensities.clear();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        EventQueue.invokeLater(() -> {
                            stateLabel.setForeground(Color.RED);
                            stateLabel.setText("Failed to build tracks");
                            Timer timer = new Timer(5000, e1 -> {
                                stateLabel.setText("Current state: Idle");
                                stateLabel.setForeground(Color.BLACK);
                            });
                            timer.start();
                        });
                        return null;
                    }
                    makeRawOutput(dataFile);
                    funnelButton.setIcon(new ImageIcon(Objects.requireNonNull(HRMSCalcFrame.class.getResource("/icons/funnel_yes.png"))));

                    // end of primary processing
                    EventQueue.invokeLater(() -> {
                        stateLabel.setForeground(new Color(6, 154, 41));
                        stateLabel.setText("Done in " + (System.currentTimeMillis() - startTime) / 1000f + " seconds!");
                        Timer timer = new Timer(5000, _ -> {
                            stateLabel.setText("Current state: Idle");
                            stateLabel.setForeground(Color.BLACK);
                        });
                        timer.start();
                    });

                    return null;
                }


            };
            worker.execute();
        });
        northPanel.add(computeButton);

        app.add(northPanel, BorderLayout.NORTH);

        app.pack();
        app.setVisible(true);

    }

    public static void main(String[] args) throws URISyntaxException, IOException {
        /*Molecule test = new Molecule(303.051); // DHQ - C15H12O7
        System.out.println("All decompositions of molecular mass " + 303.051 + ":");
        for (List<Double> decomposition : test.findDecompositions())
            System.out.println(Molecule.getDecomposedFormula(decomposition));*/
        SettingsHandler.loadSettings(); // update settings
        setupWindow();
    }
    private static void updateChart() {
        Double mass = Double.valueOf(massChoice.getSelectedItem().replaceAll(",", "."));
        List<Double> yValues = chartDataMap.get(mass); // get all intensities of m/z

        chart_data.clear();
        for (int i = 0; i < yValues.size(); i++) {
            Number intensity = yValues.get(i);
            chart_data.add(round(startTiming+scanDelay*i, 2), intensity);
        }

    }

}



