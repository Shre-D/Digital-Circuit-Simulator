package com.circuitsim.model;

import java.io.Serializable;

public class Connection implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int fromNodeNumber;
    private final int toNodeNumber;

    public Connection(int fromNodeNumber, int toNodeNumber) {
        this.fromNodeNumber = fromNodeNumber;
        this.toNodeNumber = toNodeNumber;
    }

    public int getFromNodeNumber() {
        return fromNodeNumber;
    }

    public int getToNodeNumber() {
        return toNodeNumber;
    }

    @Override
    public String toString() {
        return fromNodeNumber + " -> " + toNodeNumber;
    }
}
