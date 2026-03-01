package com.circuitsim.model;

import java.io.Serializable;

public class Node implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum NodeType {
        INPUT, OUTPUT
    }

    private final int nodeNumber;
    private NodeType nodeType;
    private int signalValue; // 0=LOW, 1=HIGH, -1=UNDEFINED
    private transient Component owner; // not serialized, avoids circular refs

    public Node(int nodeNumber, NodeType nodeType, Component owner) {
        this.nodeNumber = nodeNumber;
        this.nodeType = nodeType;
        this.owner = owner;
        this.signalValue = -1;
    }

    public int getNodeNumber() {
        return nodeNumber;
    }

    public NodeType getNodeType() {
        return nodeType;
    }

    public int getSignalValue() {
        return signalValue;
    }

    public Component getOwner() {
        return owner;
    }

    public void setSignalValue(int v) {
        this.signalValue = v;
    }

    public void setOwner(Component c) {
        this.owner = c;
    }

    @Override
    public String toString() {
        return "Node[" + nodeNumber + "," + nodeType + "=" + signalValue + "]";
    }
}
