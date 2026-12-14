package com.lefroel.HRMS.util;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.FilenameFilter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MultiFileSelectionDialog extends JDialog implements DropTargetListener {
    private boolean confirmed = false;
    private final DefaultListModel<String> fileListModel = new DefaultListModel<>();
    private final JList<String> fileList;
    private final List<File> selectedFiles = new ArrayList<>();
    private final JButton processButton;

    public MultiFileSelectionDialog(Frame owner) {
        super(owner, "Select CSV Files", true);
        setLayout(new BorderLayout(10, 10));
        setSize(500, 400);

        // Enable drag-and-drop for the entire dialog
        new DropTarget(this, DnDConstants.ACTION_COPY_OR_MOVE, this);

        // File list display with drop hint
        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Selected Files"),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));

        fileList = new JList<>(fileListModel);
        fileList.setDropTarget(new DropTarget(fileList, this));
        fileList.setDragEnabled(true);
        fileList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Custom renderer with file icons
        fileList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                                                          int index, boolean isSelected,
                                                          boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus
                );
                label.setIcon(UIManager.getIcon("FileView.fileIcon"));
                return label;
            }
        });

        JScrollPane scrollPane = new JScrollPane(fileList);
        listPanel.add(scrollPane, BorderLayout.CENTER);

        // Drop hint panel
        JPanel dropHintPanel = new JPanel(new BorderLayout());
        dropHintPanel.setBackground(new Color(240, 240, 255));
        dropHintPanel.setBorder(BorderFactory.createLineBorder(Color.BLUE, 2));
        JLabel dropLabel = new JLabel(" Drag & Drop CSV Files Here ", JLabel.CENTER);
        dropLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        dropLabel.setForeground(Color.BLUE);
        dropHintPanel.add(dropLabel);
        listPanel.add(dropHintPanel, BorderLayout.SOUTH);

        add(listPanel, BorderLayout.CENTER);

        // Button panel
        JPanel buttonPanel = new JPanel(new GridLayout(1, 3, 5, 5));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        // Add files button
        JButton addButton = new JButton("Add Files");
        addButton.addActionListener(this::addFiles);
        buttonPanel.add(addButton);

        // Remove file button
        JButton removeButton = new JButton("Remove Selected");
        removeButton.addActionListener(e -> removeSelectedFile());
        buttonPanel.add(removeButton);

        // Process button (initially disabled)
        processButton = new JButton("Process Files");
        processButton.setEnabled(false);
        processButton.addActionListener(e -> confirmSelection());
        buttonPanel.add(processButton);

        // Cancel button
        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> dispose());
        buttonPanel.add(cancelButton);

        add(buttonPanel, BorderLayout.SOUTH);
        setLocationRelativeTo(owner);
    }

    private void addFiles(ActionEvent e) {
        FileDialog fileDialog = new FileDialog(this, "Select CSV Files", FileDialog.LOAD);
        fileDialog.setMultipleMode(true);
        fileDialog.setFilenameFilter(new FilenameFilter() {
            @Override
            public boolean accept(File dir, String name) {
                return name.toLowerCase().endsWith(".csv");
            }
        });
        fileDialog.setVisible(true);

        // Get selected files (Java 7+ multiple selection)
        File[] files = fileDialog.getFiles();
        if (files.length > 0) {
            for (File file : files) {
                addFileToList(file);
            }
        }
    }

    private void addFileToList(File file) {
        if (!selectedFiles.contains(file) && file.getName().toLowerCase().endsWith(".csv")) {
            selectedFiles.add(file);
            fileListModel.addElement(file.getName() + " - " + file.getParent());
            updateProcessButtonState();
        }
    }

    private void removeSelectedFile() {
        int selectedIndex = fileList.getSelectedIndex();
        if (selectedIndex != -1) {
            selectedFiles.remove(selectedIndex);
            fileListModel.remove(selectedIndex);
            updateProcessButtonState();
        }
    }

    private void updateProcessButtonState() {
        processButton.setEnabled(!selectedFiles.isEmpty());
    }

    private void confirmSelection() {
        confirmed = true;
        dispose();
    }

    public List<File> getSelectedFiles() {
        return new ArrayList<>(selectedFiles);
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    // ================= Drag and Drop Implementation =================
    @Override
    public void dragEnter(DropTargetDragEvent dtde) {
        if (isDragAcceptable(dtde)) {
            dtde.acceptDrag(DnDConstants.ACTION_COPY);
        } else {
            dtde.rejectDrag();
        }
    }

    @Override
    public void dragOver(DropTargetDragEvent dtde) {}

    @Override
    public void dropActionChanged(DropTargetDragEvent dtde) {}

    @Override
    public void dragExit(DropTargetEvent dte) {}

    @Override
    public void drop(DropTargetDropEvent dtde) {
        try {
            if (isDragAcceptable(dtde)) {
                dtde.acceptDrop(DnDConstants.ACTION_COPY);
                Transferable transferable = dtde.getTransferable();

                if (transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    List<File> droppedFiles = (List<File>)
                            transferable.getTransferData(DataFlavor.javaFileListFlavor);

                    for (File file : droppedFiles) {
                        if (file.isDirectory()) {
                            // Add all CSV files from directory
                            File[] csvFiles = file.listFiles((dir, name) ->
                                    name.toLowerCase().endsWith(".csv"));
                            if (csvFiles != null) {
                                Arrays.stream(csvFiles).forEach(this::addFileToList);
                            }
                        } else {
                            addFileToList(file);
                        }
                    }
                    dtde.dropComplete(true);
                    return;
                }
            }
            dtde.rejectDrop();
        } catch (UnsupportedFlavorException | java.io.IOException ex) {
            ex.printStackTrace();
            dtde.rejectDrop();
        }
    }

    private boolean isDragAcceptable(DropTargetDragEvent event) {
        return event.isDataFlavorSupported(DataFlavor.javaFileListFlavor) &&
                (event.getDropAction() & DnDConstants.ACTION_COPY_OR_MOVE) != 0;
    }

    private boolean isDragAcceptable(DropTargetDropEvent event) {
        return event.isDataFlavorSupported(DataFlavor.javaFileListFlavor) &&
                (event.getDropAction() & DnDConstants.ACTION_COPY_OR_MOVE) != 0;
    }

    // Example usage
    public static void main(String[] args) {
        JFrame frame = new JFrame();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(300, 200);

        JButton openDialog = new JButton("Open File Selector");
        openDialog.addActionListener(e -> {
            MultiFileSelectionDialog dialog = new MultiFileSelectionDialog(frame);
            dialog.setVisible(true);

            if (dialog.isConfirmed()) {
                List<File> files = dialog.getSelectedFiles();
                System.out.println("Selected files:");
                for (File file : files) {
                    System.out.println(" - " + file.getAbsolutePath());
                }
                // Add your processing logic here
            }
        });

        frame.add(openDialog);
        frame.setVisible(true);
    }
}