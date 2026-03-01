package com.circuitsim.gui;

import com.circuitsim.model.Circuit;
import com.circuitsim.simulation.SimulationEngine;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.io.IOException;

public class MainWindow extends JFrame {

    private Circuit circuit;
    private final SimulationEngine engine = new SimulationEngine();
    private CircuitCanvas canvas;
    private ComponentToolbar toolbar;
    private JLabel statusBar;

    public MainWindow() {
        super("Digital Circuit Simulator");
        circuit = new Circuit("New Circuit");
        initUI();
    }

    private void initUI() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        canvas = new CircuitCanvas(circuit, engine);
        toolbar = new ComponentToolbar(canvas, engine);
        canvas.setStatusListener(msg -> statusBar.setText(msg));

        JScrollPane canvasScroll = new JScrollPane(canvas);
        canvasScroll.setWheelScrollingEnabled(true);
        canvasScroll.setBorder(null);

        add(toolbar, BorderLayout.WEST);
        add(canvasScroll, BorderLayout.CENTER);

        statusBar = new JLabel("  Ready — Select a mode from the sidebar.");
        statusBar.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusBar.setForeground(new Color(50, 50, 80));
        statusBar.setBorder(new EmptyBorder(4, 8, 4, 8));
        statusBar.setOpaque(true);
        statusBar.setBackground(new Color(230, 235, 255));
        add(statusBar, BorderLayout.SOUTH);

        setJMenuBar(buildMenuBar());

        setSize(1100, 720);
        setMinimumSize(new Dimension(800, 550));
        setLocationRelativeTo(null);

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
    }

    private JMenuBar buildMenuBar() {
        JMenuBar mb = new JMenuBar();
        mb.setBackground(new Color(40, 45, 70));

        JMenu fileMenu = darkMenu("File");
        JMenuItem newItem = darkItem("New Circuit");
        JMenuItem saveItem = darkItem("Save Circuit…");
        JMenuItem loadItem = darkItem("Load Circuit…");
        JMenuItem exitItem = darkItem("Exit");

        newItem.addActionListener(e -> newCircuit());
        saveItem.addActionListener(e -> saveCircuit());
        loadItem.addActionListener(e -> loadCircuit());
        exitItem.addActionListener(e -> System.exit(0));

        fileMenu.add(newItem);
        fileMenu.add(saveItem);
        fileMenu.add(loadItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);

        JMenu simMenu = darkMenu("Simulate");
        JMenuItem simItem = darkItem("Run Simulation");
        JMenuItem ttItem = darkItem("Truth Table…");
        JMenuItem scItem = darkItem("Check Short Circuit");

        simItem.addActionListener(e -> {
            engine.simulate(circuit);
            canvas.repaint();
        });
        ttItem.addActionListener(e -> new TruthTableDialog(this, circuit, engine).setVisible(true));
        scItem.addActionListener(e -> {
            boolean sc = engine.detectShortCircuit(circuit);
            JOptionPane.showMessageDialog(this,
                    sc ? "⚠ SHORT CIRCUIT DETECTED!\nTwo conflicting signals drive the same node."
                            : "✓ No short circuit found.",
                    "Short Circuit Check",
                    sc ? JOptionPane.ERROR_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
        });

        simMenu.add(simItem);
        simMenu.add(ttItem);
        simMenu.addSeparator();
        simMenu.add(scItem);

        JMenu helpMenu = darkMenu("Help");
        JMenuItem aboutItem = darkItem("About");
        aboutItem.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "<html><b>Digital Circuit Simulator</b><br>"
                        + "OOPS Assignment – Java Swing<br><br>"
                        + "<b>How to use:</b><br>"
                        + "1. Add components from the sidebar.<br>"
                        + "2. Switch to <i>Connect Nodes</i> mode and click two node dots to wire them.<br>"
                        + "3. In <i>Select/Move</i> mode, click a Switch to toggle it.<br>"
                        + "4. Use <i>Simulate → Truth Table</i> to see all input combinations.<br>"
                        + "5. Save/load via File menu.<br><br>"
                        + "Node colours: <font color='green'>GREEN = HIGH (1)</font> &nbsp; "
                        + "<font color='red'>RED = LOW (0)</font> &nbsp; GREY = undefined</html>",
                "About", JOptionPane.INFORMATION_MESSAGE));
        helpMenu.add(aboutItem);

        mb.add(fileMenu);
        mb.add(simMenu);
        mb.add(helpMenu);
        return mb;
    }

    private JMenu darkMenu(String text) {
        JMenu m = new JMenu(text);
        m.setForeground(Color.WHITE);
        m.setFont(new Font("SansSerif", Font.BOLD, 13));
        return m;
    }

    private JMenuItem darkItem(String text) {
        JMenuItem mi = new JMenuItem(text);
        mi.setFont(new Font("SansSerif", Font.PLAIN, 13));
        return mi;
    }

    private void newCircuit() {
        int choice = JOptionPane.showConfirmDialog(this,
                "Create a new circuit? Unsaved changes will be lost.",
                "New Circuit", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            circuit = new Circuit("New Circuit");
            canvas.setCircuit(circuit);
            toolbar = new ComponentToolbar(canvas, engine);
            statusBar.setText("  New circuit created.");
        }
    }

    private void saveCircuit() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save Circuit");
        fc.setSelectedFile(new File(circuit.getName() + ".cir"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                circuit.save(fc.getSelectedFile().getAbsolutePath());
                statusBar.setText("  Saved: " + fc.getSelectedFile().getName());
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Save failed: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadCircuit() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Load Circuit");
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                Circuit loaded = Circuit.load(fc.getSelectedFile().getAbsolutePath());
                loaded.restoreOwners();
                circuit = loaded;
                canvas.setCircuit(circuit);
                engine.simulate(circuit);
                canvas.repaint();
                statusBar.setText("  Loaded: " + fc.getSelectedFile().getName());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Load failed: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
