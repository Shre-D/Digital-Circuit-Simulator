package com.circuitsim.model;

import java.awt.*;
import java.util.UUID;

public class Switch extends Component {
    private static final long serialVersionUID = 1L;

    private boolean isOn;

    public Switch(String label, int posX, int posY, int outputNodeNum) {
        super(UUID.randomUUID().toString(), label, posX, posY);
        this.isOn = false;
        outputNodes.add(new Node(outputNodeNum, Node.NodeType.OUTPUT, this));
    }

    public boolean isOn() {
        return isOn;
    }

    public void toggle() {
        isOn = !isOn;
        evaluate();
    }

    @Override
    public void evaluate() {
        outputNodes.get(0).setSignalValue(isOn ? 1 : 0);
    }

    @Override
    public void draw(Graphics2D g) {
        int x = posX, y = posY, w = WIDTH, h = HEIGHT;

        g.setColor(isOn ? new Color(180, 255, 180) : new Color(255, 220, 220));
        g.fillRoundRect(x, y, w, h, 12, 12);
        g.setColor(isOn ? new Color(0, 140, 0) : new Color(160, 0, 0));
        g.setStroke(new BasicStroke(2f));
        g.drawRoundRect(x, y, w, h, 12, 12);

        int toggleX = isOn ? x + w - 28 : x + 8;
        g.setColor(isOn ? new Color(0, 180, 0) : new Color(200, 50, 50));
        g.fillOval(toggleX, y + 10, 20, 20);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 10));
        g.drawString(isOn ? "1" : "0", toggleX + 6, y + 24);

        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        g.drawString(isOn ? "ON" : "OFF", x + 28, y + 38);

        g.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g.setColor(new Color(80, 80, 80));
        g.drawString(label, x + 2, y - 4);

        Node out = outputNodes.get(0);
        drawNodeDot(g, x + w, y + h / 2, out.getNodeNumber(), out.getSignalValue());
    }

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
        if (outputNodes.get(0).getNodeNumber() == nodeNumber)
            return new Point(posX + WIDTH, posY + HEIGHT / 2);
        return null;
    }
}
