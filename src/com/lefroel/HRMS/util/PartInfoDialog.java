package com.lefroel.HRMS.util;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;

public class PartInfoDialog extends Dialog {
    private final JDialog dialog;
    private final JButton confirmButton;
    private Integer selectedExperiment;
    private ArrayList<JRadioButton> buttons = new ArrayList<>();

    private String processOutputValues(Double value) { // make readable string independent of locale
        return String.format("%.4f", value);
    }

    public PartInfoDialog(JFrame parent, ArrayList<Integer> numbersOfSelected,
                          ArrayList<Double> maxCorrelations) {
        super(parent, true);
        // Create the dialog
        dialog = new JDialog(parent, "Select number of parts for output", true);
        dialog.setSize(600, 200);
        dialog.setLocationRelativeTo(parent);
        dialog.setLayout(new BorderLayout());

        Panel mainPanel = new Panel(new GridLayout(4, 6));

        ButtonGroup bg = new ButtonGroup();
        for (int i = 0; i < 4; i++) {
            mainPanel.add(new JLabel((i+2) + " Parts:"));
            mainPanel.add(new JLabel(numbersOfSelected.get(i) + " masses Selected, "));
            mainPanel.add(new JLabel("MaxCorrCoef: " + processOutputValues(maxCorrelations.get(i))));
            JRadioButton button = new JRadioButton();
            mainPanel.add(button);
            buttons.add(button);
            bg.add(button);

        } // generate all lines

        // Create the confirm button
        confirmButton = new JButton("Confirm");
        confirmButton.addActionListener(_ -> {
            // Get selected index
            for (int i = 0; i < buttons.size(); i++) {
                if (buttons.get(i).isSelected()) {
                    selectedExperiment = i;
                    break;
                }
            }
            dialog.dispose(); // Close the dialog
        });

        // Add components to the dialog
        dialog.add(mainPanel, BorderLayout.CENTER);
        dialog.add(confirmButton, BorderLayout.SOUTH);
    }

    // Show the dialog and return the selected experiments
    public Integer showDialog() {
        dialog.setVisible(true);
        return selectedExperiment;
    }
}
