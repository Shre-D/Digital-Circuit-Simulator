package com.circuitsim.gui;

import com.circuitsim.model.Circuit;
import com.circuitsim.model.Connection;
import com.circuitsim.model.LED;
import com.circuitsim.model.Node;
import com.circuitsim.model.Switch;
import com.circuitsim.simulation.SimulationEngine;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

// drag and drop
public class CircuitCanvas extends JPanel {

    public enum InteractionMode {
        SELECT, CONNECT, DELETE
    }

    private Circuit circuit;
    private SimulationEngine engine;
    private InteractionMode mode = InteractionMode.SELECT;

    // dragging state
    private com.circuitsim.model.Component dragging = null;
    private int dragOffX, dragOffY;

    // connection state
    private Integer pendingFromNode = null; // first node clicked for a connection

    // status callback
    private StatusListener statusListener;

    public interface StatusListener {
        void onStatus(String msg);
    }

    public CircuitCanvas(Circuit circuit, SimulationEngine engine) {
        this.circuit = circuit;
        this.engine = engine;
        setBackground(new Color(245, 248, 255));
        setPreferredSize(new Dimension(900, 650));

        MouseAdapter ma = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                handlePress(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                handleRelease(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                handleDrag(e);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    public void setStatusListener(StatusListener sl) {
        statusListener = sl;
    }

    private void status(String msg) {
        if (statusListener != null)
            statusListener.onStatus(msg);
    }

    // mode
    public void setMode(InteractionMode m) {
        this.mode = m;
        pendingFromNode = null;
        repaint();
    }

    public InteractionMode getMode() {
        return mode;
    }

    // circuit swap (after load)
    public void setCircuit(Circuit c) {
        this.circuit = c;
        pendingFromNode = null;
        dragging = null;
        repaint();
    }

    public Circuit getCircuit() {
        return circuit;
    }

    // mouse handlers
    private void handlePress(MouseEvent e) {
        int mx = e.getX(), my = e.getY();

        if (mode == InteractionMode.DELETE && SwingUtilities.isLeftMouseButton(e)) {
            com.circuitsim.model.Component hit = findComponent(mx, my);
            if (hit != null) {
                circuit.removeConnectionsFor(hit);
                circuit.removeComponent(hit);
                runSim();
                status("Deleted: " + hit.getLabel());
            }
            return;
        }

        if (mode == InteractionMode.SELECT) {
            if (SwingUtilities.isRightMouseButton(e)) {
                com.circuitsim.model.Component hit = findComponent(mx, my);
                if (hit != null) {
                    circuit.removeConnectionsFor(hit);
                    circuit.removeComponent(hit);
                    runSim();
                    status("Deleted: " + hit.getLabel());
                }
                return;
            }
            // check if click is switch to toggle
            com.circuitsim.model.Component hit = findComponent(mx, my);
            if (hit instanceof Switch) {
                ((Switch) hit).toggle();
                runSim();
                status("Switch " + hit.getLabel() + " → " + (((Switch) hit).isOn() ? "ON" : "OFF"));
                return;
            }
            if (hit != null) {
                dragging = hit;
                dragOffX = mx - hit.getPosX();
                dragOffY = my - hit.getPosY();
            }
        }

        if (mode == InteractionMode.CONNECT) {
            int nodeNum = findNearestNode(mx, my, 15);
            if (nodeNum < 0) {
                status("Click near a node dot to connect.");
                return;
            }
            if (pendingFromNode == null) {
                pendingFromNode = nodeNum;
                status("From node " + nodeNum + " — now click target node.");
            } else {
                int from = pendingFromNode;
                int to = nodeNum;
                pendingFromNode = null;
                Node fromNode = circuit.findNode(from);
                Node toNode = circuit.findNode(to);
                if (fromNode == null || toNode == null) {
                    status("Node not found.");
                    return;
                }
                // validate direction: output -> input
                if (fromNode.getNodeType() == Node.NodeType.INPUT
                        && toNode.getNodeType() == Node.NodeType.OUTPUT) {
                    // user clicked input first then output — swap so it's always output→input
                    int tmp = from;
                    from = to;
                    to = tmp;
                }
                fromNode = circuit.findNode(from);
                toNode = circuit.findNode(to);
                if (fromNode.getNodeType() != Node.NodeType.OUTPUT) {
                    status("From node must be an OUTPUT node.");
                    return;
                }
                if (toNode.getNodeType() != Node.NodeType.INPUT) {
                    status("To node must be an INPUT node.");
                    return;
                }
                if (circuit.connectionExists(from, to)) {
                    status("Connection already exists.");
                    return;
                }
                circuit.addConnection(new Connection(from, to));
                runSim();
                status("Connected " + from + " → " + to);
            }
        }
    }

    private void handleRelease(MouseEvent e) {
        dragging = null;
    }

    private void handleDrag(MouseEvent e) {
        if (dragging != null && mode == InteractionMode.SELECT) {
            int nx = e.getX() - dragOffX;
            int ny = e.getY() - dragOffY;
            dragging.setPos(Math.max(0, nx), Math.max(0, ny));
            repaint();
        }
    }

    private com.circuitsim.model.Component findComponent(int x, int y) {
        List<com.circuitsim.model.Component> comps = new ArrayList<>(circuit.getComponents());
        for (int i = comps.size() - 1; i >= 0; i--)
            if (comps.get(i).contains(x, y))
                return comps.get(i);
        return null;
    }

    // bfs
    private int findNearestNode(int x, int y, int radius) {
        int bestDist = radius + 1, bestNum = -1;
        for (com.circuitsim.model.Component c : circuit.getComponents()) {
            List<Node> all = new ArrayList<>(c.getInputNodes());
            all.addAll(c.getOutputNodes());
            for (Node n : all) {
                Point p = c.getNodeScreenPoint(n.getNodeNumber());
                if (p == null)
                    continue;
                int d = (int) p.distance(x, y);
                if (d < bestDist) {
                    bestDist = d;
                    bestNum = n.getNodeNumber();
                }
            }
        }
        return bestNum;
    }

    void runSim() {
        engine.simulate(circuit);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(new Color(220, 225, 240));
        g.setStroke(new BasicStroke(0.5f));
        for (int x = 0; x < getWidth(); x += 20)
            g.drawLine(x, 0, x, getHeight());
        for (int y = 0; y < getHeight(); y += 20)
            g.drawLine(0, y, getWidth(), y);

        drawWires(g);

        for (com.circuitsim.model.Component c : circuit.getComponents()) {
            c.draw(g);
        }

        // pending connection indicator
        if (pendingFromNode != null) {
            Node n = circuit.findNode(pendingFromNode);
            if (n != null) {
                com.circuitsim.model.Component owner = n.getOwner();
                Point p = owner != null ? owner.getNodeScreenPoint(pendingFromNode) : null;
                if (p != null) {
                    g.setColor(new Color(255, 140, 0, 180));
                    g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                            1f, new float[] { 6f, 4f }, 0f));
                    g.drawOval(p.x - 10, p.y - 10, 20, 20);
                    g.setFont(new Font("SansSerif", Font.BOLD, 11));
                    g.setColor(new Color(200, 80, 0));
                    g.drawString("From: " + pendingFromNode, 8, 20);
                }
            }
        }

        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.setColor(new Color(80, 80, 200, 180));
        g.drawString("Mode: " + mode, getWidth() - 130, 20);
    }

    private void drawWires(Graphics2D g) {
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (Connection cn : circuit.getConnections()) {
            com.circuitsim.model.Component fromComp = circuit.findOwner(cn.getFromNodeNumber());
            com.circuitsim.model.Component toComp = circuit.findOwner(cn.getToNodeNumber());
            if (fromComp == null || toComp == null)
                continue;

            Point fp = fromComp.getNodeScreenPoint(cn.getFromNodeNumber());
            Point tp = toComp.getNodeScreenPoint(cn.getToNodeNumber());
            if (fp == null || tp == null)
                continue;

            Node fromNode = circuit.findNode(cn.getFromNodeNumber());
            int sig = fromNode != null ? fromNode.getSignalValue() : -1;
            g.setColor(sig == 1 ? new Color(0, 160, 0) : sig == 0 ? new Color(180, 0, 0) : Color.DARK_GRAY);
            g.drawLine(fp.x, fp.y, tp.x, tp.y);

            // mid point dot
            int mx = (fp.x + tp.x) / 2, my = (fp.y + tp.y) / 2;
            g.fillOval(mx - 4, my - 4, 8, 8);
        }
    }
}
