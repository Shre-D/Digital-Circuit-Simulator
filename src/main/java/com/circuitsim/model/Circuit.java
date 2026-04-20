package com.circuitsim.model;

import java.io.*;
import java.util.*;

public class Circuit implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;
    private final List<Component> components = new ArrayList<>();
    private final List<Connection> connections = new ArrayList<>();
    private int nextNodeNumber = 1;

    public Circuit(String name) {
        this.name = name;
    }

    public int allocateNodeNumber() {
        return nextNodeNumber++;
    }

    public void addComponent(Component c) {
        components.add(c);
    }

    public void removeComponent(Component c) {
        components.remove(c);
    }

    public List<Component> getComponents() {
        return Collections.unmodifiableList(components);
    }

    public Node findNode(int number) {
        for (Component c : components) {
            Node n = c.getNodeByNumber(number);
            if (n != null)
                return n;
        }
        return null;
    }

    public Component findOwner(int nodeNumber) {
        for (Component c : components) {
            if (c.getNodeByNumber(nodeNumber) != null)
                return c;
        }
        return null;
    }

    public void addConnection(Connection cn) {
        connections.add(cn);
    }

    public void removeConnection(Connection cn) {
        connections.remove(cn);
    }

    public void removeConnectionsFor(Component c) {
        List<Integer> nums = new ArrayList<>();
        for (Node n : c.getInputNodes())
            nums.add(n.getNodeNumber());
        for (Node n : c.getOutputNodes())
            nums.add(n.getNodeNumber());
        connections.removeIf(cn -> nums.contains(cn.getFromNodeNumber())
                || nums.contains(cn.getToNodeNumber()));
    }

    public List<Connection> getConnections() {
        return Collections.unmodifiableList(connections);
    }

    public boolean connectionExists(int from, int to) {
        for (Connection cn : connections)
            if (cn.getFromNodeNumber() == from && cn.getToNodeNumber() == to)
                return true;
        return false;
    }

    public String getName() {
        return name;
    }

    public void setName(String n) {
        name = n;
    }

    public void save(String path) throws IOException {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(path))) {
            oos.writeObject(this);
        }
    }

    public static Circuit load(String path) throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(path))) {
            return (Circuit) ois.readObject();
        }
    }

    // restore transient owner refs after deserialization
    public void restoreOwners() {
        for (Component c : components) {
            for (Node n : c.getInputNodes())
                n.setOwner(c);
            for (Node n : c.getOutputNodes())
                n.setOwner(c);
        }
    }
}
