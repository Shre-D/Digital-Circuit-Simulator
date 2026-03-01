package com.circuitsim.simulation;

import com.circuitsim.model.*;

import java.util.*;

public class SimulationEngine {

    public boolean simulate(Circuit circuit) {
        List<Component> components = new ArrayList<>(circuit.getComponents());
        List<Connection> connections = new ArrayList<>(circuit.getConnections());

        // reset non-switch signals
        for (Component c : components) {
            if (!(c instanceof Switch)) {
                for (Node n : c.getInputNodes())
                    n.setSignalValue(-1);
                for (Node n : c.getOutputNodes())
                    n.setSignalValue(-1);
            }
        }

        // evaluate switches
        for (Component c : components) {
            if (c instanceof Switch)
                c.evaluate();
        }

        // auto-ground open LED inputs
        for (Component c : components) {
            if (c instanceof LED) {
                Node in = c.getInputNodes().get(0);
                boolean connected = false;
                for (Connection cn : connections)
                    if (cn.getToNodeNumber() == in.getNodeNumber()) {
                        connected = true;
                        break;
                    }
                if (!connected)
                    in.setSignalValue(0); // GND
            }
        }

        // propagate signals
        boolean changed = true;
        int maxIter = components.size() + 10;
        while (changed && maxIter-- > 0) {
            changed = false;

            for (Connection cn : connections) {
                Node from = circuit.findNode(cn.getFromNodeNumber());
                Node to = circuit.findNode(cn.getToNodeNumber());
                if (from == null || to == null)
                    continue;
                if (from.getSignalValue() != -1 && to.getSignalValue() != from.getSignalValue()) {
                    to.setSignalValue(from.getSignalValue());
                    changed = true;
                }
            }

            for (Component c : components) {
                if (c instanceof Switch)
                    continue;
                boolean allDefined = c.getInputNodes().stream()
                        .allMatch(n -> n.getSignalValue() != -1);
                if (allDefined) {
                    int prevOut = c.getOutputNodes().isEmpty() ? -2
                            : c.getOutputNodes().get(0).getSignalValue();
                    c.evaluate();
                    int newOut = c.getOutputNodes().isEmpty() ? -2
                            : c.getOutputNodes().get(0).getSignalValue();
                    if (newOut != prevOut)
                        changed = true;
                }
            }
        }

        // detect short circuit
        return detectShortCircuit(circuit);
    }

    // short circuit = two different output signals driving the same input
    public boolean detectShortCircuit(Circuit circuit) {

        Map<Integer, List<Integer>> drivers = new HashMap<>();
        for (Connection cn : circuit.getConnections()) {
            Node from = circuit.findNode(cn.getFromNodeNumber());
            if (from == null || from.getSignalValue() == -1)
                continue;
            drivers.computeIfAbsent(cn.getToNodeNumber(), k -> new ArrayList<>())
                    .add(from.getSignalValue());
        }
        for (Map.Entry<Integer, List<Integer>> e : drivers.entrySet()) {
            List<Integer> vals = e.getValue();
            if (vals.contains(0) && vals.contains(1))
                return true;
        }
        return false;
    }

    // truth table for all switch combinations
    public int[][] generateTruthTable(Circuit circuit) {
        List<Switch> switches = new ArrayList<>();
        List<LED> leds = new ArrayList<>();

        for (Component c : circuit.getComponents()) {
            if (c instanceof Switch)
                switches.add((Switch) c);
            if (c instanceof LED)
                leds.add((LED) c);
        }

        int n = switches.size();
        int rows = (int) Math.pow(2, n);
        int cols = n + leds.size();
        int[][] table = new int[rows + 1][cols]; // row 0 = header (node numbers)

        for (int i = 0; i < n; i++)
            table[0][i] = switches.get(i).getOutputNodes().get(0).getNodeNumber();
        for (int i = 0; i < leds.size(); i++)
            table[0][n + i] = leds.get(i).getInputNodes().get(0).getNodeNumber();

        // save current switch states
        boolean[] saved = new boolean[n];
        for (int i = 0; i < n; i++)
            saved[i] = switches.get(i).isOn();

        for (int row = 0; row < rows; row++) {

            for (int i = 0; i < n; i++) {
                boolean val = ((row >> (n - 1 - i)) & 1) == 1;
                if (val != switches.get(i).isOn())
                    switches.get(i).toggle();
                switches.get(i).evaluate();
            }
            simulate(circuit);

            for (int i = 0; i < n; i++)
                table[row + 1][i] = switches.get(i).getOutputNodes().get(0).getSignalValue();
            for (int i = 0; i < leds.size(); i++)
                table[row + 1][n + i] = leds.get(i).getInputNodes().get(0).getSignalValue();
        }

        // restore switch states
        for (int i = 0; i < n; i++) {
            if (saved[i] != switches.get(i).isOn())
                switches.get(i).toggle();
            switches.get(i).evaluate();
        }
        simulate(circuit);

        return table;
    }
}
