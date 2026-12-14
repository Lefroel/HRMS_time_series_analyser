package com.lefroel.HRMS.util;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;

public class PickPointsDialog extends Dialog {
    private final JDialog dialog;
    private final JButton confirmButton;
    private ArrayList<Integer> selectedExperiments = new ArrayList<>();
    private ArrayList<JRadioButton> buttons = new ArrayList<>();

    public PickPointsDialog(JFrame parent, int numberOfExperiments, int partNumber) {
        super(parent, true);
        // Create the dialog
        dialog = new JDialog(parent, "Select points for parameters calculation", true);
        dialog.setSize(40*numberOfExperiments+40, 200);
        dialog.setLocationRelativeTo(parent);
        dialog.setLayout(new BorderLayout());

        Panel buttonPanel = new Panel(new GridLayout(partNumber-1, numberOfExperiments-1));

        for (int i = 0; i < partNumber-1; i++) {
            ButtonGroup bg = new ButtonGroup();
            buttonPanel.add(new JLabel("Point " + (i + 1) + ":"));
            for (int j = 2; j < numberOfExperiments; j++) {
                JRadioButton button = new JRadioButton(Integer.toString(j));
                bg.add(button);
                buttons.add(button);
                buttonPanel.add(button);
            }
        } // generate all the buttons

        // Create the confirm button
        confirmButton = new JButton("Confirm");
        confirmButton.addActionListener(_ -> {
            // Get the selected indices
            ArrayList<Integer> tempList = new ArrayList<>();
            for (JRadioButton button : buttons) {
                if (button.isSelected()) tempList.add(Integer.parseInt(button.getText()));
            }
            for (int num : tempList) if (!selectedExperiments.contains(num-1)) selectedExperiments.add(num-1);
            selectedExperiments.add(0);
            selectedExperiments.add(numberOfExperiments-1);
            Collections.sort(selectedExperiments);
            dialog.dispose(); // Close the dialog
        });

        // Add components to the dialog
        dialog.add(buttonPanel, BorderLayout.CENTER);
        dialog.add(confirmButton, BorderLayout.SOUTH);
    }

    // Show the dialog and return the selected experiments
    public ArrayList<Integer> showDialog() {
        selectedExperiments.clear(); // Reset the selection
        dialog.setVisible(true); // Show the dialog (blocks until closed)
        return selectedExperiments; // Return the selected experiments
    }
}
