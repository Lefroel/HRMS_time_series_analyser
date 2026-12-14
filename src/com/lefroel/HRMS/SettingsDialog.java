package com.lefroel.HRMS;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.URISyntaxException;

import static com.lefroel.HRMS.SettingsHandler.inputSeparator;
import static com.lefroel.HRMS.SettingsHandler.outputSeparator;
import static com.lefroel.HRMS.SettingsHandler.startTiming;
import static com.lefroel.HRMS.SettingsHandler.scanDelay;
import static com.lefroel.HRMS.SettingsHandler.ppm;
import static com.lefroel.HRMS.SettingsHandler.intensityThreshold;

public class SettingsDialog extends Dialog {

    public SettingsDialog(Frame parent) throws URISyntaxException, IOException {
        super(parent, true);

        SettingsHandler.loadSettings(); // Load from prefs into static variables

        Panel northPanel = new Panel();
        northPanel.setLayout(new GridLayout(6, 2));

        Label s0 = new Label("Input separator");
        Choice ch0 = new Choice();
        ch0.add(";");
        ch0.add(",");
        ch0.select(inputSeparator);

        Label s1 = new Label("Output separator");
        Choice ch1 = new Choice();
        ch1.add(";");
        ch1.add(",");
        ch1.select(outputSeparator);

        Label s2 = new Label("Error in PPM");
        TextField t2 = new TextField(String.valueOf(ppm));

        Label s3 = new Label("Experiment start timing in min");
        TextField t3 = new TextField(String.valueOf(startTiming));

        Label s4 = new Label("Delay between scans in min");
        TextField t4 = new TextField(String.valueOf(scanDelay));

        Label s5 = new Label("Intensity threshold for raw output");
        TextField t5 = new TextField(String.valueOf(intensityThreshold));

        northPanel.add(s0);
        northPanel.add(ch0);
        northPanel.add(s1);
        northPanel.add(ch1);
        northPanel.add(s2);
        northPanel.add(t2);
        northPanel.add(s3);
        northPanel.add(t3);
        northPanel.add(s4);
        northPanel.add(t4);
        northPanel.add(s5);
        northPanel.add(t5);
        this.add(BorderLayout.CENTER, northPanel);


        Panel southPanel = new Panel();
        southPanel.setLayout(new FlowLayout());
        Button save = new Button("Save");
        save.addActionListener(_ -> {
            inputSeparator = ch0.getSelectedItem();
            outputSeparator = ch1.getSelectedItem();
            try {
                ppm = Double.parseDouble(t2.getText());
            } catch (Exception _) {
                JOptionPane.showMessageDialog(this, "PPM value invalid", "Result", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                startTiming = Double.parseDouble(t3.getText());
            } catch (Exception _) {
                JOptionPane.showMessageDialog(this, "Experiment start timing value invalid", "Result", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                scanDelay = Double.parseDouble(t4.getText());
            } catch (Exception _) {
                JOptionPane.showMessageDialog(this, "Delay between scans value invalid", "Result", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                intensityThreshold = Double.parseDouble(t5.getText());
            } catch (Exception _) {
                JOptionPane.showMessageDialog(this, "Intensity threshold value invalid", "Result", JOptionPane.ERROR_MESSAGE);
                return;
            }
            SettingsHandler.saveSettings();
            this.dispose();
        });
        southPanel.add(save);
        Button cancel = new Button("Cancel");
        cancel.addActionListener(_ -> this.dispose());
        southPanel.add(cancel);
        this.add(BorderLayout.SOUTH, southPanel);


        this.setSize(300,120);
        this.setTitle("Settings");
        this.setLocation(100, 200);
        this.pack();

    }

}