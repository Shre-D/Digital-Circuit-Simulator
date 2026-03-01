package com.circuitsim.gui;

import com.circuitsim.model.Circuit;
import com.circuitsim.model.LED;
import com.circuitsim.model.Switch;
import com.circuitsim.simulation.SimulationEngine;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.util.*;
import java.util.List;

public class TruthTableDialog extends JDialog {

    public TruthTableDialog(JFrame parent, Circuit circuit, SimulationEngine engine) {
        super(parent, "Truth Table & Circuit Analysis", true);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(28, 32, 50));

        boolean shortCircuit = engine.detectShortCircuit(circuit);
        int[][] table = engine.generateTruthTable(circuit);

        List<Switch> switches = new ArrayList<>();
        List<LED> leds = new ArrayList<>();
        for (com.circuitsim.model.Component c : circuit.getComponents()) {
            if (c instanceof Switch)
                switches.add((Switch) c);
            if (c instanceof LED)
                leds.add((LED) c);
        }

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(35, 40, 65));
        header.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel title = new JLabel("Circuit Truth Table");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        header.add(title, BorderLayout.WEST);

        JLabel scLabel = new JLabel(shortCircuit ? "⚠ SHORT CIRCUIT DETECTED" : "✓ No Short Circuit");
        scLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        scLabel.setForeground(shortCircuit ? new Color(255, 80, 80) : new Color(80, 210, 80));
        header.add(scLabel, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        if (switches.isEmpty()) {
            JLabel noSw = new JLabel("No switches in circuit.", SwingConstants.CENTER);
            noSw.setForeground(new Color(180, 180, 180));
            noSw.setFont(new Font("SansSerif", Font.ITALIC, 14));
            noSw.setOpaque(true);
            noSw.setBackground(new Color(40, 45, 70));
            add(noSw, BorderLayout.CENTER);
        } else {

            String[] colNames = new String[switches.size() + leds.size()];
            for (int i = 0; i < switches.size(); i++)
                colNames[i] = switches.get(i).getLabel() + " (N" + table[0][i] + ")";
            for (int i = 0; i < leds.size(); i++)
                colNames[switches.size() + i] = leds.get(i).getLabel()
                        + " (N" + table[0][switches.size() + i] + ")";

            int rows = table.length - 1;
            Object[][] data = new Object[rows][colNames.length];
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < colNames.length; c++)
                    data[r][c] = table[r + 1][c] == -1 ? "?" : table[r + 1][c];

            DefaultTableModel model = new DefaultTableModel(data, colNames) {
                @Override
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            };
            JTable jt = new JTable(model);
            jt.setFont(new Font("Monospaced", Font.PLAIN, 13));
            jt.setRowHeight(24);
            jt.setBackground(new Color(40, 45, 70));
            jt.setForeground(Color.WHITE);
            jt.setGridColor(new Color(70, 75, 110));
            jt.getTableHeader().setBackground(new Color(55, 100, 180));
            jt.getTableHeader().setForeground(Color.WHITE);
            jt.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
            jt.setSelectionBackground(new Color(80, 120, 200));

            // cell colors: 1=green, 0=red, ?=gray
            jt.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
                @Override
                public java.awt.Component getTableCellRendererComponent(
                        JTable t, Object v, boolean sel, boolean foc, int row, int col) {
                    super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                    setHorizontalAlignment(JLabel.CENTER);
                    if ("1".equals(String.valueOf(v))) {
                        setBackground(new Color(30, 100, 30));
                        setForeground(Color.WHITE);
                    } else if ("0".equals(String.valueOf(v))) {
                        setBackground(new Color(90, 20, 20));
                        setForeground(Color.WHITE);
                    } else {
                        setBackground(new Color(80, 80, 80));
                        setForeground(Color.LIGHT_GRAY);
                    }
                    if (sel)
                        setBackground(new Color(80, 120, 200));
                    return this;
                }
            });

            JScrollPane sp = new JScrollPane(jt);
            sp.setBackground(new Color(28, 32, 50));
            sp.setBorder(new EmptyBorder(5, 10, 5, 10));
            add(sp, BorderLayout.CENTER);
        }

        if (shortCircuit) {
            JPanel sc = new JPanel();
            sc.setBackground(new Color(80, 20, 20));
            sc.setBorder(new EmptyBorder(8, 12, 8, 12));
            JLabel scDetail = new JLabel(
                    "<html><b style='color:#ff6060'>⚠ Short Circuit!</b>"
                            + " Two conflicting output signals (0 and 1) are driving the same node. "
                            + "Check your connections.</html>");
            scDetail.setForeground(new Color(255, 200, 200));
            sc.add(scDetail);
            add(sc, BorderLayout.SOUTH);
        }

        JButton close = new JButton("Close");
        close.setBackground(new Color(60, 80, 160));
        close.setForeground(Color.WHITE);
        close.setFocusPainted(false);
        close.setBorderPainted(false);
        close.addActionListener(e -> dispose());
        JPanel btnPanel = new JPanel();
        btnPanel.setBackground(new Color(35, 40, 65));
        btnPanel.add(close);
        if (!shortCircuit)
            add(btnPanel, BorderLayout.SOUTH);

        setSize(680, 480);
        setLocationRelativeTo(parent);
    }
}
