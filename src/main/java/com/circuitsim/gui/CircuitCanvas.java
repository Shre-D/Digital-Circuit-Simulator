package com.circuitsim.gui;

import com.circuitsim.model.Circuit;
import com.circuitsim.model.Connection;
import com.circuitsim.model.Node;
import com.circuitsim.model.Switch;
import com.circuitsim.simulation.SimulationEngine;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

public class CircuitCanvas extends JPanel {

    public enum InteractionMode {
        SELECT, CONNECT, DELETE
    }

    private static final int GRID          = 20;
    private static final int COMP_W        = 80;
    private static final int COMP_H        = 60;
    private static final int NODE_RADIUS   = 15;  // hit detection radius
    private static final int WIRE_HIT      = 8;   // px from wire line to count as a hit

    private Circuit circuit;
    private SimulationEngine engine;
    private InteractionMode mode = InteractionMode.SELECT;

    // drag state
    private com.circuitsim.model.Component dragging = null;
    private int dragOffX, dragOffY;
    private int pressX, pressY;
    private int dragPrevX, dragPrevY; // previous snapped position for dirty-rect repaint

    // hover state (updated by mouseMoved/Dragged)
    private com.circuitsim.model.Component hoveredComp  = null;
    private Connection                     hoveredWire  = null;
    private int                            hoveredNode  = -1;
    private int                            mouseX = -1, mouseY = -1;

    // connection state
    private Integer pendingFromNode = null;

    private StatusListener statusListener;

    public interface StatusListener {
        void onStatus(String msg);
    }

    public CircuitCanvas(Circuit circuit, SimulationEngine engine) {
        this.circuit = circuit;
        this.engine  = engine;
        setBackground(new Color(245, 248, 255));
        setPreferredSize(new Dimension(900, 650));

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { handlePress(e);   }
            @Override public void mouseReleased(MouseEvent e) { handleRelease(e); }
            @Override public void mouseDragged(MouseEvent e)  { handleDrag(e);    }
            @Override public void mouseMoved(MouseEvent e)    { handleMove(e);    }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    public void setStatusListener(StatusListener sl) { statusListener = sl; }
    private void status(String msg) { if (statusListener != null) statusListener.onStatus(msg); }

    public void setMode(InteractionMode m) {
        mode            = m;
        pendingFromNode = null;
        hoveredComp     = null;
        hoveredWire     = null;
        hoveredNode     = -1;
        repaint();
    }

    public InteractionMode getMode() { return mode; }

    public void setCircuit(Circuit c) {
        circuit         = c;
        pendingFromNode = null;
        dragging        = null;
        hoveredComp     = null;
        hoveredWire     = null;
        repaint();
    }

    public Circuit getCircuit() { return circuit; }

    // ── mouse handlers ────────────────────────────────────────────────────────

    private void handleMove(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
        updateHover(mouseX, mouseY);
        repaint();
    }

    private void handlePress(MouseEvent e) {
        int mx = e.getX(), my = e.getY();

        if (mode == InteractionMode.DELETE && SwingUtilities.isLeftMouseButton(e)) {
            com.circuitsim.model.Component hit = findComponent(mx, my);
            if (hit != null) {
                circuit.removeConnectionsFor(hit);
                circuit.removeComponent(hit);
                hoveredComp = null;
                runSim();
                status("Deleted: " + hit.getLabel());
            } else {
                Connection wire = findNearestConnection(mx, my);
                if (wire != null) {
                    circuit.removeConnection(wire);
                    hoveredWire = null;
                    runSim();
                    status("Wire deleted.");
                }
            }
            return;
        }

        if (mode == InteractionMode.SELECT) {
            if (SwingUtilities.isRightMouseButton(e)) {
                com.circuitsim.model.Component hit = findComponent(mx, my);
                if (hit != null) {
                    circuit.removeConnectionsFor(hit);
                    circuit.removeComponent(hit);
                    hoveredComp = null;
                    runSim();
                    status("Deleted: " + hit.getLabel());
                }
                return;
            }
            pressX = mx;
            pressY = my;
            com.circuitsim.model.Component hit = findComponent(mx, my);
            if (hit != null) {
                dragging   = hit;
                dragOffX   = mx - hit.getPosX();
                dragOffY   = my - hit.getPosY();
                dragPrevX  = hit.getPosX();
                dragPrevY  = hit.getPosY();
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }
            return;
        }

        if (mode == InteractionMode.CONNECT) {
            int nodeNum = findNearestNode(mx, my);
            if (nodeNum < 0) {
                status("Click near a node dot to connect.");
                return;
            }
            if (pendingFromNode == null) {
                pendingFromNode = nodeNum;
                status("From node " + nodeNum + " — now click the target node.");
                repaint();
            } else {
                int from = pendingFromNode;
                int to   = nodeNum;
                pendingFromNode = null;

                Node fromNode = circuit.findNode(from);
                Node toNode   = circuit.findNode(to);
                if (fromNode == null || toNode == null) {
                    status("Node not found.");
                    repaint();
                    return;
                }
                // auto-swap if user clicked input → output
                if (fromNode.getNodeType() == Node.NodeType.INPUT
                        && toNode.getNodeType() == Node.NodeType.OUTPUT) {
                    int tmp = from; from = to; to = tmp;
                    fromNode = circuit.findNode(from);
                    toNode   = circuit.findNode(to);
                }
                if (fromNode.getNodeType() != Node.NodeType.OUTPUT) {
                    status("Source must be an OUTPUT node.");
                    repaint();
                    return;
                }
                if (toNode.getNodeType() != Node.NodeType.INPUT) {
                    status("Target must be an INPUT node.");
                    repaint();
                    return;
                }
                if (circuit.connectionExists(from, to)) {
                    status("Connection already exists.");
                    repaint();
                    return;
                }
                circuit.addConnection(new Connection(from, to));
                runSim();
                status("Connected " + from + " → " + to);
            }
        }
    }

    private void handleRelease(MouseEvent e) {
        if (mode == InteractionMode.SELECT && dragging instanceof Switch) {
            int dx = Math.abs(e.getX() - pressX);
            int dy = Math.abs(e.getY() - pressY);
            if (dx <= 6 && dy <= 6) {
                ((Switch) dragging).toggle();
                runSim();
                status("Switch " + dragging.getLabel()
                        + " → " + (((Switch) dragging).isOn() ? "ON" : "OFF"));
            }
        }
        dragging = null;
        updateHover(e.getX(), e.getY());
        repaint();
    }

    private void handleDrag(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
        if (dragging != null && mode == InteractionMode.SELECT) {
            int nx = Math.max(0, snapGrid(e.getX() - dragOffX));
            int ny = Math.max(0, snapGrid(e.getY() - dragOffY));
            if (nx != dragPrevX || ny != dragPrevY) {
                // repaint the union of old and new bounding boxes (plus padding for highlight)
                int pad = 20;
                int rx = Math.min(dragPrevX, nx) - pad;
                int ry = Math.min(dragPrevY, ny) - pad;
                int rw = Math.abs(nx - dragPrevX) + COMP_W + pad * 2;
                int rh = Math.abs(ny - dragPrevY) + COMP_H + pad * 2;
                dragging.setPos(nx, ny);
                dragPrevX = nx;
                dragPrevY = ny;
                repaint(rx, ry, rw, rh);
            }
        } else {
            repaint();
        }
    }

    // ── hover state ───────────────────────────────────────────────────────────

    private void updateHover(int mx, int my) {
        hoveredComp = findComponent(mx, my);
        hoveredWire = (mode == InteractionMode.DELETE || mode == InteractionMode.SELECT)
                ? findNearestConnection(mx, my) : null;
        hoveredNode = (mode == InteractionMode.CONNECT) ? findNearestNode(mx, my) : -1;

        if (mode == InteractionMode.SELECT) {
            if (dragging != null) {
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            } else if (hoveredComp instanceof Switch) {
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            } else if (hoveredComp != null) {
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            } else {
                setCursor(Cursor.getDefaultCursor());
            }
        } else if (mode == InteractionMode.DELETE) {
            setCursor((hoveredComp != null || hoveredWire != null)
                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getDefaultCursor());
        } else {
            setCursor(hoveredNode >= 0
                    ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                    : Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        }
    }

    // ── search helpers ────────────────────────────────────────────────────────

    private com.circuitsim.model.Component findComponent(int x, int y) {
        List<com.circuitsim.model.Component> comps = new ArrayList<>(circuit.getComponents());
        for (int i = comps.size() - 1; i >= 0; i--)
            if (comps.get(i).contains(x, y))
                return comps.get(i);
        return null;
    }

    private int findNearestNode(int x, int y) {
        int bestDist = NODE_RADIUS + 1, bestNum = -1;
        for (com.circuitsim.model.Component c : circuit.getComponents()) {
            List<Node> all = new ArrayList<>(c.getInputNodes());
            all.addAll(c.getOutputNodes());
            for (Node n : all) {
                Point p = c.getNodeScreenPoint(n.getNodeNumber());
                if (p == null) continue;
                int d = (int) p.distance(x, y);
                if (d < bestDist) { bestDist = d; bestNum = n.getNodeNumber(); }
            }
        }
        return bestNum;
    }

    private Connection findNearestConnection(int x, int y) {
        for (Connection cn : circuit.getConnections()) {
            com.circuitsim.model.Component from = circuit.findOwner(cn.getFromNodeNumber());
            com.circuitsim.model.Component to   = circuit.findOwner(cn.getToNodeNumber());
            if (from == null || to == null) continue;
            Point fp = from.getNodeScreenPoint(cn.getFromNodeNumber());
            Point tp = to.getNodeScreenPoint(cn.getToNodeNumber());
            if (fp == null || tp == null) continue;
            if (segmentDist(x, y, fp.x, fp.y, tp.x, tp.y) <= WIRE_HIT)
                return cn;
        }
        return null;
    }

    private double segmentDist(int px, int py, int x1, int y1, int x2, int y2) {
        double dx = x2 - x1, dy = y2 - y1;
        if (dx == 0 && dy == 0) return Math.hypot(px - x1, py - y1);
        double t = Math.max(0, Math.min(1,
                ((px - x1) * dx + (py - y1) * dy) / (dx * dx + dy * dy)));
        return Math.hypot(px - (x1 + t * dx), py - (y1 + t * dy));
    }

    private int snapGrid(int v) {
        return Math.round((float) v / GRID) * GRID;
    }

    void runSim() {
        engine.simulate(circuit);
        repaint();
    }

    // ── rendering ─────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawGrid(g);
        drawWires(g);

        for (com.circuitsim.model.Component c : circuit.getComponents())
            c.draw(g);

        drawHoverHighlight(g);
        drawNodeHighlights(g);
        drawPendingConnection(g);
        drawModeIndicator(g);
    }

    private void drawGrid(Graphics2D g) {
        g.setColor(new Color(215, 220, 238));
        g.setStroke(new BasicStroke(0.5f));
        for (int x = 0; x < getWidth();  x += GRID) g.drawLine(x, 0, x, getHeight());
        for (int y = 0; y < getHeight(); y += GRID) g.drawLine(0, y, getWidth(), y);
    }

    private void drawWires(Graphics2D g) {
        for (Connection cn : circuit.getConnections()) {
            com.circuitsim.model.Component fromComp = circuit.findOwner(cn.getFromNodeNumber());
            com.circuitsim.model.Component toComp   = circuit.findOwner(cn.getToNodeNumber());
            if (fromComp == null || toComp == null) continue;

            Point fp = fromComp.getNodeScreenPoint(cn.getFromNodeNumber());
            Point tp = toComp.getNodeScreenPoint(cn.getToNodeNumber());
            if (fp == null || tp == null) continue;

            Node fromNode = circuit.findNode(cn.getFromNodeNumber());
            int sig = fromNode != null ? fromNode.getSignalValue() : -1;

            boolean wireHovered = cn == hoveredWire;

            Color base = sig == 1 ? new Color(0, 160, 0)
                       : sig == 0 ? new Color(180, 0, 0)
                       : new Color(80, 80, 90);
            if (wireHovered) base = new Color(220, 55, 55);

            // glow for active wires (skip during drag to keep framerate high)
            if (sig >= 0 && !wireHovered && dragging == null) {
                g.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 40));
                g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(fp.x, fp.y, tp.x, tp.y);
            }

            g.setColor(base);
            g.setStroke(new BasicStroke(
                    wireHovered ? 3.5f : 2f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1f, wireHovered ? new float[]{6f, 3f} : null, 0f));
            g.drawLine(fp.x, fp.y, tp.x, tp.y);

            // midpoint dot
            int mx = (fp.x + tp.x) / 2, my = (fp.y + tp.y) / 2;
            g.fillOval(mx - 4, my - 4, 8, 8);
        }
    }

    private void drawHoverHighlight(Graphics2D g) {
        if (hoveredComp == null || dragging != null) return;
        int x = hoveredComp.getPosX(), y = hoveredComp.getPosY();

        Color fill, border;
        if (mode == InteractionMode.DELETE) {
            fill   = new Color(220, 50, 50, 55);
            border = new Color(200, 50, 50, 180);
        } else if (hoveredComp instanceof Switch) {
            fill   = new Color(50, 200, 50, 45);
            border = new Color(30, 160, 30, 190);
        } else {
            fill   = new Color(80, 120, 220, 45);
            border = new Color(70, 100, 210, 180);
        }

        g.setColor(fill);
        g.fillRoundRect(x - 5, y - 5, COMP_W + 10, COMP_H + 10, 14, 14);
        g.setColor(border);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{5f, 3f}, 0f));
        g.drawRoundRect(x - 5, y - 5, COMP_W + 10, COMP_H + 10, 14, 14);
    }

    private void drawNodeHighlights(Graphics2D g) {
        if (mode != InteractionMode.CONNECT) return;
        for (com.circuitsim.model.Component c : circuit.getComponents()) {
            List<Node> all = new ArrayList<>(c.getInputNodes());
            all.addAll(c.getOutputNodes());
            for (Node n : all) {
                Point p = c.getNodeScreenPoint(n.getNodeNumber());
                if (p == null) continue;

                boolean isPending = pendingFromNode != null && n.getNodeNumber() == pendingFromNode;
                boolean isHovered = n.getNodeNumber() == hoveredNode;

                if (isPending) {
                    g.setColor(new Color(255, 140, 0, 90));
                    g.fillOval(p.x - 13, p.y - 13, 26, 26);
                    g.setColor(new Color(230, 110, 0));
                    g.setStroke(new BasicStroke(2f));
                    g.drawOval(p.x - 9, p.y - 9, 18, 18);
                } else if (isHovered) {
                    g.setColor(new Color(60, 140, 255, 90));
                    g.fillOval(p.x - 13, p.y - 13, 26, 26);
                    g.setColor(new Color(40, 110, 230));
                    g.setStroke(new BasicStroke(2f));
                    g.drawOval(p.x - 9, p.y - 9, 18, 18);
                }
            }
        }
    }

    private void drawPendingConnection(Graphics2D g) {
        if (pendingFromNode == null || mouseX < 0) return;
        Node n = circuit.findNode(pendingFromNode);
        if (n == null) return;
        com.circuitsim.model.Component owner = n.getOwner();
        Point p = owner != null ? owner.getNodeScreenPoint(pendingFromNode) : null;
        if (p == null) return;

        // rubber-band line to cursor
        g.setColor(new Color(255, 140, 0, 210));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                1f, new float[]{7f, 4f}, 0f));
        g.drawLine(p.x, p.y, mouseX, mouseY);

        // arrowhead hint
        double angle = Math.atan2(mouseY - p.y, mouseX - p.x);
        int ax = mouseX - (int)(10 * Math.cos(angle));
        int ay = mouseY - (int)(10 * Math.sin(angle));
        g.setStroke(new BasicStroke(2f));
        g.drawLine(ax, ay, mouseX - (int)(6 * Math.cos(angle - 0.5)), mouseY - (int)(6 * Math.sin(angle - 0.5)));
        g.drawLine(ax, ay, mouseX - (int)(6 * Math.cos(angle + 0.5)), mouseY - (int)(6 * Math.sin(angle + 0.5)));

        // label
        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        g.setColor(new Color(190, 80, 0));
        g.drawString("From: " + pendingFromNode, 8, 20);
    }

    private void drawModeIndicator(Graphics2D g) {
        String text = switch (mode) {
            case SELECT  -> "SELECT / MOVE";
            case CONNECT -> "CONNECT NODES";
            case DELETE  -> "DELETE";
        };
        Color fg = switch (mode) {
            case SELECT  -> new Color(60, 70, 190);
            case CONNECT -> new Color(170, 90, 10);
            case DELETE  -> new Color(170, 30, 30);
        };
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(text);
        int tx = getWidth() - tw - 18, ty = 22;

        g.setColor(new Color(255, 255, 255, 200));
        g.fillRoundRect(tx - 8, ty - 15, tw + 16, 22, 10, 10);
        g.setColor(new Color(fg.getRed(), fg.getGreen(), fg.getBlue(), 60));
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(tx - 8, ty - 15, tw + 16, 22, 10, 10);
        g.setColor(fg);
        g.drawString(text, tx, ty);
    }
}
