package com.circuitsim.model;

import java.awt.*;
import java.util.UUID;

public class Gate extends Component {
    private static final long serialVersionUID = 1L;

    public enum GateType {
        AND, OR, NOT, XOR
    }

    private final GateType gateType;

    public Gate(String label, GateType type, int posX, int posY, int[] inputNodeNums, int outputNodeNum) {
        super(UUID.randomUUID().toString(), label, posX, posY);
        this.gateType = type;

        for (int n : inputNodeNums)
            inputNodes.add(new Node(n, Node.NodeType.INPUT, this));
        outputNodes.add(new Node(outputNodeNum, Node.NodeType.OUTPUT, this));
    }

    public GateType getGateType() {
        return gateType;
    }

    @Override
    public void evaluate() {
        int out;
        if (gateType == GateType.NOT) {
            int a = inputNodes.get(0).getSignalValue();
            out = (a == -1) ? -1 : (a == 0 ? 1 : 0);
        } else {
            int a = inputNodes.get(0).getSignalValue();
            int b = inputNodes.get(1).getSignalValue();
            if (a == -1 || b == -1) {
                out = -1;
            } else {
                switch (gateType) {
                    case AND:
                        out = (a & b);
                        break;
                    case OR:
                        out = (a | b);
                        break;
                    case XOR:
                        out = (a ^ b);
                        break;
                    default:
                        out = -1;
                }
            }
        }
        outputNodes.get(0).setSignalValue(out);
    }

    @Override
    public void draw(Graphics2D g) {
        int x = posX, y = posY, w = WIDTH, h = HEIGHT;

        g.setColor(new Color(220, 235, 255));
        g.fillRoundRect(x, y, w, h, 16, 16);
        g.setColor(new Color(50, 90, 180));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, 16, 16);

        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        FontMetrics fm = g.getFontMetrics();
        String txt = gateType.name();
        g.drawString(txt, x + (w - fm.stringWidth(txt)) / 2, y + h / 2 + fm.getAscent() / 2 - 2);

        g.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g.setColor(new Color(80, 80, 80));
        g.drawString(label, x + 2, y - 4);

        drawNodes(g);
    }

    private void drawNodes(Graphics2D g) {
        int spacing = HEIGHT / (inputNodes.size() + 1);
        for (int i = 0; i < inputNodes.size(); i++) {
            Node nd = inputNodes.get(i);
            int nx = posX;
            int ny = posY + spacing * (i + 1);
            drawNodeDot(g, nx, ny, nd.getNodeNumber(), nd.getSignalValue());
        }
        Node out = outputNodes.get(0);
        int ox = posX + WIDTH;
        int oy = posY + HEIGHT / 2;
        drawNodeDot(g, ox, oy, out.getNodeNumber(), out.getSignalValue());
    }

    // green = HIGH, red = LOW, grey = undefined
    private void drawNodeDot(Graphics2D g, int x, int y, int num, int sig) {
        Color dot = sig == 1 ? new Color(0, 180, 0) : sig == 0 ? new Color(180, 0, 0) : Color.GRAY;
        g.setColor(dot);
        g.fillOval(x - 5, y - 5, 10, 10);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1f));
        g.drawOval(x - 5, y - 5, 10, 10);
        g.setFont(new Font("Monospaced", Font.BOLD, 10));
        g.drawString(String.valueOf(num), x + 7, y + 4);
    }

    @Override
    public Point getNodeScreenPoint(int nodeNumber) {
        int spacing = HEIGHT / (inputNodes.size() + 1);
        for (int i = 0; i < inputNodes.size(); i++) {
            if (inputNodes.get(i).getNodeNumber() == nodeNumber)
                return new Point(posX, posY + spacing * (i + 1));
        }
        if (outputNodes.get(0).getNodeNumber() == nodeNumber)
            return new Point(posX + WIDTH, posY + HEIGHT / 2);
        return null;
    }
}
