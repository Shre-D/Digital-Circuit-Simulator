package com.circuitsim.model;

import java.awt.*;
import java.util.UUID;

public class LED extends Component {
    private static final long serialVersionUID = 1L;

    private boolean isLit;

    public LED(String label, int posX, int posY, int inputNodeNum) {
        super(UUID.randomUUID().toString(), label, posX, posY);
        this.isLit = false;
        inputNodes.add(new Node(inputNodeNum, Node.NodeType.INPUT, this));
    }

    public boolean isLit() {
        return isLit;
    }

    public void setLit(boolean v) {
        isLit = v;
    }

    @Override
    public void evaluate() {
        int sig = inputNodes.get(0).getSignalValue();
        isLit = (sig == 1);
    }

    @Override
    public void draw(Graphics2D g) {
        int cx = posX + WIDTH / 2;
        int cy = posY + HEIGHT / 2;
        int r = 22;

        if (isLit) {
            for (int i = 5; i > 0; i--) {
                int alpha = 30 * i;
                g.setColor(new Color(0, 255, 0, Math.min(alpha, 255)));
                g.fillOval(cx - r - i * 4, cy - r - i * 4, (r + i * 4) * 2, (r + i * 4) * 2);
            }
        }

        g.setColor(isLit ? new Color(0, 230, 60) : new Color(60, 60, 60));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.setColor(isLit ? new Color(0, 140, 0) : new Color(30, 30, 30));
        g.setStroke(new BasicStroke(2.5f));
        g.drawOval(cx - r, cy - r, r * 2, r * 2);

        g.setColor(new Color(255, 255, 255, 90));
        g.fillOval(cx - r / 2, cy - r / 2, r / 2, r / 3);

        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.PLAIN, 10));
        g.drawString(label, posX + 2, posY - 4);

        Node in = inputNodes.get(0);
        drawNodeDot(g, posX, posY + HEIGHT / 2, in.getNodeNumber(), in.getSignalValue());
    }

    private void drawNodeDot(Graphics2D g, int x, int y, int num, int sig) {
        Color dot = sig == 1 ? new Color(0, 180, 0) : sig == 0 ? new Color(180, 0, 0) : Color.GRAY;
        g.setColor(dot);
        g.fillOval(x - 5, y - 5, 10, 10);
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(1f));
        g.drawOval(x - 5, y - 5, 10, 10);
        g.setFont(new Font("Monospaced", Font.BOLD, 10));
        g.drawString(String.valueOf(num), x - 18, y + 4);
    }

    @Override
    public Point getNodeScreenPoint(int nodeNumber) {
        if (inputNodes.get(0).getNodeNumber() == nodeNumber)
            return new Point(posX, posY + HEIGHT / 2);
        return null;
    }
}
