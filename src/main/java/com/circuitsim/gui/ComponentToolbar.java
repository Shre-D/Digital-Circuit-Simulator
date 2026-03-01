package com.circuitsim.gui;

import com.circuitsim.model.Circuit;
import com.circuitsim.model.Gate;
import com.circuitsim.model.LED;
import com.circuitsim.model.Switch;
import com.circuitsim.simulation.SimulationEngine;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

public class ComponentToolbar extends JPanel {

    private final CircuitCanvas canvas;
    private final SimulationEngine engine;

    private int nextX = 50, nextY = 50;
    private static final int STEP_X = 120, STEP_Y = 100;

    public ComponentToolbar(CircuitCanvas canvas, SimulationEngine engine) {
        this.canvas = canvas;
        this.engine = engine;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(new Color(30, 35, 55));
        setBorder(new EmptyBorder(10, 8, 10, 8));
        setPreferredSize(new Dimension(140, 600));

        addSectionLabel("Logic Gates");
        addComponentButton("AND Gate", "AND", new Color(70, 130, 220));
        addComponentButton("OR Gate", "OR", new Color(70, 130, 220));
        addComponentButton("NOT Gate", "NOT", new Color(70, 130, 220));
        addComponentButton("XOR Gate", "XOR", new Color(70, 130, 220));

        add(Box.createVerticalStrut(12));
        addSectionLabel("I/O");
        addComponentButton("Switch", "SWITCH", new Color(50, 170, 80));
        addComponentButton("LED", "LED", new Color(200, 160, 30));

        add(Box.createVerticalStrut(20));
        addSectionLabel("Interact");
        addModeButton("Select / Move", CircuitCanvas.InteractionMode.SELECT, new Color(80, 80, 160));
        addModeButton("Connect Nodes", CircuitCanvas.InteractionMode.CONNECT, new Color(160, 80, 30));
        addModeButton("Delete", CircuitCanvas.InteractionMode.DELETE, new Color(160, 40, 40));
    }

    private void addSectionLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(new Color(180, 190, 220));
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setAlignmentX(LEFT_ALIGNMENT);
        lbl.setBorder(new EmptyBorder(6, 0, 2, 0));
        add(lbl);
    }

    private void addComponentButton(String label, String type, Color color) {
        JButton btn = styledButton(label, color);
        btn.addActionListener(e -> placeComponent(type));
        add(btn);
        add(Box.createVerticalStrut(4));
    }

    private void addModeButton(String label, CircuitCanvas.InteractionMode targetMode, Color color) {
        JButton btn = styledButton(label, color);
        btn.addActionListener(e -> canvas.setMode(targetMode));
        add(btn);
        add(Box.createVerticalStrut(4));
    }

    private JButton styledButton(String label, Color bg) {
        JButton btn = new JButton(label);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setAlignmentX(LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(130, 30));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(bg.brighter());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                btn.setBackground(bg);
            }
        });
        return btn;
    }

    private void placeComponent(String type) {
        Circuit circuit = canvas.getCircuit();
        int px = nextX, py = nextY;
        advancePosition();

        String label;
        switch (type) {
            case "AND":
                label = "G" + (circuit.getComponents().size() + 1);
                int[] andIn = { circuit.allocateNodeNumber(), circuit.allocateNodeNumber() };
                int andOut = circuit.allocateNodeNumber();
                circuit.addComponent(new Gate(label, Gate.GateType.AND, px, py, andIn, andOut));
                break;
            case "OR":
                label = "G" + (circuit.getComponents().size() + 1);
                int[] orIn = { circuit.allocateNodeNumber(), circuit.allocateNodeNumber() };
                int orOut = circuit.allocateNodeNumber();
                circuit.addComponent(new Gate(label, Gate.GateType.OR, px, py, orIn, orOut));
                break;
            case "NOT":
                label = "G" + (circuit.getComponents().size() + 1);
                int[] notIn = { circuit.allocateNodeNumber() };
                int notOut = circuit.allocateNodeNumber();
                circuit.addComponent(new Gate(label, Gate.GateType.NOT, px, py, notIn, notOut));
                break;
            case "XOR":
                label = "G" + (circuit.getComponents().size() + 1);
                int[] xorIn = { circuit.allocateNodeNumber(), circuit.allocateNodeNumber() };
                int xorOut = circuit.allocateNodeNumber();
                circuit.addComponent(new Gate(label, Gate.GateType.XOR, px, py, xorIn, xorOut));
                break;
            case "SWITCH":
                label = "SW" + (circuit.getComponents().size() + 1);
                int swOut = circuit.allocateNodeNumber();
                circuit.addComponent(new Switch(label, px, py, swOut));
                break;
            case "LED":
                label = "LED" + (circuit.getComponents().size() + 1);
                int ledIn = circuit.allocateNodeNumber();
                circuit.addComponent(new LED(label, px, py, ledIn));
                break;
        }
        canvas.runSim();
    }

    private void advancePosition() {
        nextX += STEP_X;
        if (nextX > 700) {
            nextX = 50;
            nextY += STEP_Y;
        }
        if (nextY > 500) {
            nextY = 50;
        }
    }
}
