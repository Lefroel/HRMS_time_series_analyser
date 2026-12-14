package com.lefroel.HRMS.util;

import javax.swing.*;
import java.awt.*;

public class CalcParameterDialog extends JDialog {
    private boolean confirmed = false; // To track if OK was pressed
    /* min Intensity group - choice
       min Determination Coefficient - double
    *  max minRatio - double
    */
    private final JSpinner minIntensity;
    private final JSpinner maxIntensity;
    private final JSpinner minCorr;
    private final JSpinner maxCorr;
    private final JSpinner minRatio;
    private final JSpinner maxRatio;
    private final JSpinner minSharpChange;
    private final JSpinner maxSharpChange;

    public CalcParameterDialog(Frame owner, int minIntensity, int maxIntensity,
                               double minCorr, double maxCorr,
                               double minRatio, double maxRatio,
                               double minSharp, double maxSharp) {
        super(owner, "Set M/z selection Parameters", true); // Modal dialog

        setLayout(new GridLayout(10, 2, 5, 5));

        // Minimal Intensity group
        add(new JLabel("Minimum Intensity:"));
        this.minIntensity = new JSpinner(new SpinnerNumberModel(minIntensity, 0, 1000000000, 10000));
        add(this.minIntensity);
        add(new JLabel("Maximum Intensity:"));
        this.maxIntensity = new JSpinner(new SpinnerNumberModel(maxIntensity, 0, 1000000000, 10000));
        add(this.maxIntensity);

        // Minimal Determination Coefficient
        add(new JLabel("Minimum Correlation Coefficient:"));
        this.minCorr = new JSpinner(new SpinnerNumberModel(minCorr, 0d, 1d, 0.01));
        add(this.minCorr);
        add(new JLabel("Maximum Correlation Coefficient:"));
        this.maxCorr = new JSpinner(new SpinnerNumberModel(maxCorr, 0d, 1d, 0.01));
        add(this.maxCorr);

        // Maximum Ratio
        add(new JLabel("Minimum Ratio"));
        this.minRatio = new JSpinner(new SpinnerNumberModel(minRatio, 0d, 1d, 0.01));
        add(this.minRatio);
        add(new JLabel("Maximum Ratio"));
        this.maxRatio = new JSpinner(new SpinnerNumberModel(maxRatio, 0d, 1d, 0.01));
        add(this.maxRatio);

        // Initial Sharp Change
        add(new JLabel("Minimum Initial Sharp Change"));
        this.minSharpChange = new JSpinner(new SpinnerNumberModel(minSharp, 0d, 1d, 0.01));
        add(this.minSharpChange);
        add(new JLabel("Maximum Initial Sharp Change"));
        this.maxSharpChange = new JSpinner(new SpinnerNumberModel(maxSharp, 0d, 1d, 0.01));
        add(this.maxSharpChange);

        // Buttons
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");

        okButton.addActionListener(_ -> {
            confirmed = true; // Mark as confirmed
            dispose(); // Close the dialog
        });

        cancelButton.addActionListener(_ -> dispose()); // Close the dialog

        add(okButton);
        add(cancelButton);

        pack();
        setLocationRelativeTo(owner); // Center relative to the parent
    }

    public int getMinIntensity() {
        return (int) minIntensity.getValue();
    }

    public int getMaxIntensity() {
        return (int) maxIntensity.getValue();
    }

    public double getMinCorr() {
        return (double) minCorr.getValue();
    }

    public double getMaxCorr() {
        return (double) maxCorr.getValue();
    }

    public double getMinRatio() {
        return (double) minRatio.getValue();
    }

    public double getMaxRatio() {
        return (double) maxRatio.getValue();
    }

    public double getMinSharpChange() {
        return (double) minSharpChange.getValue();
    }

    public double getMaxSharpChange() {
        return (double) maxSharpChange.getValue();
    }
    // Check if OK was pressed
    public boolean isConfirmed() {
        return confirmed;
    }
}
