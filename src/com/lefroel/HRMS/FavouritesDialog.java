package com.lefroel.HRMS;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static com.lefroel.HRMS.SettingsHandler.favouriteMasses;

public class FavouritesDialog extends JDialog {

    private final DefaultListModel<Double> listModel;
    private final JList<Double> cardList;
    private boolean confirmed = false; // Flag to check if OK was pressed

    public FavouritesDialog(Frame parent) {
        super(parent, "Favourite m/z values", true); // Modal dialog

        List<Double> initialMasses = favouriteMasses;

        this.listModel = new DefaultListModel<>();
        if (initialMasses != null) {
            for (Double value : initialMasses) {
                listModel.addElement(value);
            }
        }
        this.cardList = new JList<>(listModel);
        this.cardList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // Allow single selection for removal
        initializeGUI();
    }

    private void initializeGUI() {
        setLayout(new BorderLayout());

        // Create the list and scroll pane
        JScrollPane scrollPane = new JScrollPane(cardList);
        scrollPane.setPreferredSize(new Dimension(300, 200)); // Set preferred size for the list area

        // Create input panel for adding new cards
        JPanel inputPanel = new JPanel(new FlowLayout());
        JTextField inputField = new JTextField(10);
        JButton addButton = new JButton("Add m/z");
        addButton.setEnabled(false); // Initially disabled until valid input is provided

        inputField.getDocument().addDocumentListener(new DocumentListener() {
            private void updateButton() {
                String text = inputField.getText().trim();
                addButton.setEnabled(isValidDouble(text));
            }

            @Override
            public void insertUpdate(DocumentEvent e) { updateButton(); }
            @Override
            public void removeUpdate(DocumentEvent e) { updateButton(); }
            @Override
            public void changedUpdate(DocumentEvent e) { updateButton(); }
        });

        addButton.addActionListener(_ -> {
            String text = inputField.getText().trim();
            if (isValidDouble(text)) {
                try {
                    double value = Double.parseDouble(text);
                    listModel.addElement(value);
                    inputField.setText(""); // Clear the input field after adding
                } catch (NumberFormatException ex) {
                    // Should not happen if isValidDouble is correct, but handle just in case
                    JOptionPane.showMessageDialog(FavouritesDialog.this,
                            "Error parsing number: " + text, "Input Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        inputPanel.add(new JLabel("New Value:"));
        inputPanel.add(inputField);
        inputPanel.add(addButton);

        // Create button panel
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton removeButton = new JButton("Remove Selected");
        JButton okButton = new JButton("OK");
        JButton cancelButton = new JButton("Cancel");

        removeButton.addActionListener(_ -> {
            int selectedIndex = cardList.getSelectedIndex();
            if (selectedIndex != -1) {
                listModel.remove(selectedIndex);
            } else {
                JOptionPane.showMessageDialog(FavouritesDialog.this,
                        "Please select a card to remove.", "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        okButton.addActionListener(_ -> {
            confirmed = true;
            dispose(); // Close the dialog
        });

        cancelButton.addActionListener(_ -> {
            // 'confirmed' remains false, listModel changes are discarded implicitly
            dispose(); // Close the dialog
        });

        buttonPanel.add(removeButton);
        buttonPanel.add(Box.createHorizontalGlue()); // Pushes OK/Cancel to the right
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);

        // Add components to the dialog
        add(scrollPane, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.NORTH);
        add(buttonPanel, BorderLayout.SOUTH);

        pack(); // Size the dialog based on components
        setLocationRelativeTo(getParent()); // Center the dialog relative to the parent frame
    }

    // Helper method to validate double input
    private boolean isValidDouble(String str) {
        if (str == null || str.trim().isEmpty()) {
            return false;
        }
        try {
            Double.parseDouble(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // Method to retrieve the list of values after the dialog closes
    public List<Double> getCardValues() {
        if (confirmed) {
            List<Double> values = new ArrayList<>();
            for (int i = 0; i < listModel.getSize(); i++) {
                values.add(listModel.getElementAt(i));
            }
            return values;
        } else {
            return null; // Or return the original list if dialog was cancelled
        }
    }
}
