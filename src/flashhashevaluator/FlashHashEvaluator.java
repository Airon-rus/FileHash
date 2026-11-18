/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package flashhashevaluator;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.TransferHandler;
import javax.swing.UIManager;

/**
 *
 * @author design
 */
public class FlashHashEvaluator extends JFrame {

    private JComboBox<String> algoDropdown;
    private JLabel statusLabel;
    private JTextArea resultArea;

    public FlashHashEvaluator() {
        // Set up the Main Window Frame
        setTitle("File Hash Evaluator & Clipboard Copy");
        setSize(550, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); // Center window on screen
        setLayout(new BorderLayout(10, 10));
        
        // 1. Top Panel: Algorithm Selection
        JPanel topPanel = new JPanel();
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 5, 10));
        topPanel.add(new JLabel("Select Algorithm: "));
        
        String[] algorithms = {"SHA-256", "MD5", "SHA-1", "SHA-512", "SHA-384"};
        algoDropdown = new JComboBox<>(algorithms);
        topPanel.add(algoDropdown);
        add(topPanel, BorderLayout.NORTH);
        
        // 2. Center Panel: Drag and Drop Landing Zone
        JLabel dropZone = new JLabel("DRAG & DROP FILE HERE", SwingConstants.CENTER);
        dropZone.setFont(new Font("Arial", Font.BOLD, 16));
        dropZone.setOpaque(true);
        dropZone.setBackground(new Color(240, 245, 250));
        dropZone.setForeground(new Color(70, 130, 180));
        dropZone.setBorder(BorderFactory.createDashedBorder(new Color(70, 130, 180), 3, 5, 2, true));
        
        // Set up Drag and Drop Logic
        dropZone.setTransferHandler(new TransferHandler() {
            @Override
            public boolean canImport(TransferHandler.TransferSupport support) {
                // Only accept file drops
                return
support.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
                }
            @Override
            public boolean importData(TransferHandler.TransferSupport support) {
                if (!canImport(support)) {
                    return false;
                }
                
                try {
                    // Extract the dropped file
                    Transferable transferable = support.getTransferable();
                    List<File> files = (List<File>)
transferable.getTransferData(DataFlavor.javaFileListFlavor);
                    
                    if (files != null && !files.isEmpty()) {
                        File droppedFile = files.get(0); // Take the first file dropped
                        processFile(droppedFile);
                        return true;
                    }
                } catch (Exception e) {
                    JOptionPane.showMessageDialog(FlashHashEvaluator.this, "Failed to process dropped file: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
                return false;
            }
        });
        add(dropZone, BorderLayout.CENTER);
        
        // 3. Bottom Panel: Results Display
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 5));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 10, 10));
        
        statusLabel = new JLabel("Status: Ready. Drop a file to begin.");
        statusLabel.setFont(new Font("Arial", Font.ITALIC, 12));
        bottomPanel.add(statusLabel, BorderLayout.NORTH);
        
        resultArea = new JTextArea(4, 40);
        resultArea.setEditable(false);
        resultArea.setLineWrap(true);
        resultArea.setWrapStyleWord(true);
        resultArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(resultArea);
        
        bottomPanel.add(scrollPane, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    /**
    * Triggers the hash calculation, displays the result, and copies it to
    the clipboard.
    */
    private void processFile(File file) {
        String selectedAlgorithm = (String) algoDropdown.getSelectedItem();
        statusLabel.setText("Status: Calculating hash for " + file.getName() + "...");
        resultArea.setText(""); // Clear previous text
        
        // Use a background worker thread so the GUI doesn't freeze on huge files
        
        new Thread(() -> {
            try {
                String hashResult = calculateFileHash(file.getAbsolutePath(), selectedAlgorithm);
                
                // Copy to OS Clipboard
                copyToClipboard(hashResult);
                
                // Update GUI components on safety completion
                javax.swing.SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("Status: Success! Hash copied to your clipboard.");
                    resultArea.setText(
                        "File: " + file.getName() + "\n" +
                        "Algorithm: " + selectedAlgorithm + "\n" +
                        "Hash: " + hashResult
                    );
                });
                
            } catch (NoSuchAlgorithmException e) {
                showGuiError("Unsupported algorithm context.");
            } catch (IOException e) {
                showGuiError("Error reading file: " + e.getMessage());
            }
        }).start();
    }
    
    private void showGuiError(String errorMsg) {
        javax.swing.SwingUtilities.invokeLater(() -> {
            statusLabel.setText("Status: Error encountered.");
            resultArea.setText(errorMsg);
        });
    }

    /**
    * Copies a string directly to the system clipboard.
    */
    public static void copyToClipboard(String text) {
        StringSelection stringSelection = new StringSelection(text);
        Clipboard clipboard =
    Toolkit.getDefaultToolkit().getSystemClipboard();
        clipboard.setContents(stringSelection, null);
    }
    
    /**
    * Computes the hash of a file using an 8 KB streaming buffer.
    */
    public static String calculateFileHash(String filePath, String algorithm)
            throws NoSuchAlgorithmException, IOException {
        MessageDigest digest = MessageDigest.getInstance(algorithm);
        byte[] buffer = new byte[8192];
        int bytesRead;
    
        try (InputStream fis = new FileInputStream(filePath)) {
            while ((bytesRead = fis.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }
    
        byte[] hashBytes = digest.digest();
        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
        }
        public static void main(String[] args) {
        // Set native system UI theme
        try {
            
UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
        // Fallback gracefully
        }
        
        // Start the application layout frame
        javax.swing.SwingUtilities.invokeLater(() -> {
            new FlashHashEvaluator().setVisible(true);
        });
    }
}
    
    

