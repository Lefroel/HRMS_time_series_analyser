package com.lefroel.HRMS;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.prefs.Preferences;

class SettingsHandler {

    private static final Preferences prefs = Preferences.userNodeForPackage(com.lefroel.HRMS.HRMSCalcFrame.class);

    // Define keys for your settings
    private static final String INPUT_SEPARATOR_KEY = "InputSeparator";
    private static final String OUTPUT_SEPARATOR_KEY = "OutputSeparator";
    private static final String INTENSITY_THRESHOLD_KEY = "IntensityThreshold";
    private static final String START_TIMING_KEY = "StartTiming";
    private static final String SCAN_DELAY_KEY = "ScanDelay";
    private static final String PPM_KEY = "PPM";
    private static final String FAVOURITE_IONS_KEY = "FavouriteIons";

    // Declare your settings variables (replace these with your actual variable names)
    protected static String inputSeparator;
    protected static String outputSeparator;
    protected static double intensityThreshold;
    protected static double startTiming;
    protected static double scanDelay;
    protected static double ppm;
    protected static List<Double> favouriteMasses;

    private static String getDefaultSeparator() {
        if (java.util.Locale.getDefault().toString().equals("ru_RU")) {
            return ";";
        } else {
            return ",";
        }
    }

    /**
     * Loads settings from Preferences. If a setting doesn't exist, a default value is used.
     */
    public static void loadSettings() {
        // Load Input Separator with default based on locale
        String defaultSeparator = getDefaultSeparator();
        inputSeparator = prefs.get(INPUT_SEPARATOR_KEY, defaultSeparator);
        outputSeparator = prefs.get(OUTPUT_SEPARATOR_KEY, defaultSeparator);

        // Load other settings with defaults
        intensityThreshold = prefs.getDouble(INTENSITY_THRESHOLD_KEY, 100.0);
        startTiming = prefs.getDouble(START_TIMING_KEY, 3.0);
        scanDelay = prefs.getDouble(SCAN_DELAY_KEY, 2.2);
        ppm = prefs.getDouble(PPM_KEY, 5.0);

        favouriteMasses = loadFavouriteMassesFromPreferences();
    }

    /**
     * Saves the current values of the settings to Preferences.
     */
    public static void saveSettings() {
        prefs.put(INPUT_SEPARATOR_KEY, inputSeparator);
        prefs.put(OUTPUT_SEPARATOR_KEY, outputSeparator);
        prefs.putDouble(INTENSITY_THRESHOLD_KEY, intensityThreshold);
        prefs.putDouble(START_TIMING_KEY, startTiming);
        prefs.putDouble(SCAN_DELAY_KEY, scanDelay);
        prefs.putDouble(PPM_KEY, ppm);
        saveFavouriteMassesToPreferences();
    }

    /**
     * Loads the favourite ions list from preferences.
     * @return A list of Double values representing the favourite ions. Returns an empty list if none are stored or on error.
     */
    protected static List<Double> loadFavouriteMassesFromPreferences() {
        List<Double> ions = new ArrayList<>();
        String prefString = prefs.get(FAVOURITE_IONS_KEY, ""); // Get the string, default to empty if not found
        if (!prefString.isEmpty()) {
            String[] parts = prefString.split(";"); // Split the string back into parts
            for (String part : parts) {
                try {
                    // Trim whitespace and parse each part
                    ions.add(Double.parseDouble(part.trim()));
                } catch (NumberFormatException e) {
                    // Log the error or ignore invalid entries if necessary
                    System.err.println("Warning: Could not parse stored favourite ion value: " + part);
                }
            }
        }
        return ions;
    }

    protected static void saveFavouriteMassesToPreferences() {
        if (favouriteMasses == null) {
            prefs.put(FAVOURITE_IONS_KEY, ""); // Store empty string if list is null
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < favouriteMasses.size(); i++) {
            if (i > 0) {
                sb.append(";"); // Use semicolon as a separator
            }
            sb.append(favouriteMasses.get(i));
        }
        prefs.put(FAVOURITE_IONS_KEY, sb.toString()); // Store the string representation
    }
}
