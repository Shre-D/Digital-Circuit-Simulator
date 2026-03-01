package com.circuitsim.model;

import java.awt.Graphics2D;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public abstract class Component implements Serializable {
    private static final long serialVersionUID = 1L;

    protected String id;
    protected String label;
    protected int posX, posY;
    protected final int WIDTH = 80;
    protected final int HEIGHT = 60;

    protected List<Node> inputNodes = new ArrayList<>();
    protected List<Node> outputNodes = new ArrayList<>();

    public Component(String id, String label, int posX, int posY) {
        this.id = id;
        this.label = label;
        this.posX = posX;
        this.posY = posY;
    }

    public List<Node> getInputNodes() {
        return inputNodes;
    }

    public List<Node> getOutputNodes() {
        return outputNodes;
    }

    public Node getNodeByNumber(int n) {
        for (Node nd : inputNodes)
            if (nd.getNodeNumber() == n)
                return nd;
        for (Node nd : outputNodes)
            if (nd.getNodeNumber() == n)
                return nd;
        return null;
    }

    public int getPosX() {
        return posX;
    }

    public int getPosY() {
        return posY;
    }

    public void setPos(int x, int y) {
        posX = x;
        posY = y;
    }

    public boolean contains(int mx, int my) {
        return mx >= posX && mx <= posX + WIDTH && my >= posY && my <= posY + HEIGHT;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public abstract void evaluate();

    public abstract void draw(Graphics2D g);

    public abstract java.awt.Point getNodeScreenPoint(int nodeNumber);
}
