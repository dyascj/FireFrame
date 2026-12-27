package com.fireframe.home;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// A TV may list a game console and the port it is plugged into as two inputs.
final class HdmiPorts {
    static final String TILE = "fireframe:inputs"; // a dock entry, never an Android package

    static final class Port {
        final String id, label;
        Port(String id, String label) {
            this.id = id;
            this.label = label;
        }
    }

    private final List<Port> ports = new ArrayList<>();
    private final Set<String> ids = new HashSet<>();

    void add(String id, String parent, boolean hidden, CharSequence label) {
        if (id == null || id.isEmpty() || hidden || (parent != null && !parent.isEmpty()) || !ids.add(id)) return;
        ports.add(new Port(id, label == null ? "" : label.toString().trim()));
    }

    List<Port> list() {
        // Hardware IDs often end in HW2, HW3, etc. They are not the HDMI numbers on the TV.
        Collections.sort(ports, (a, b) -> a.id.length() == b.id.length()
                ? a.id.compareTo(b.id) : a.id.length() - b.id.length());
        Set<String> labels = new HashSet<>(), repeated = new HashSet<>();
        for (Port port : ports) {
            String key = port.label.toUpperCase(Locale.ROOT);
            if (!labels.add(key)) repeated.add(key);
        }
        labels.removeAll(repeated);
        List<Port> result = new ArrayList<>();
        int next = 1;
        for (Port port : ports) {
            String label = port.label;
            if (label.isEmpty() || repeated.contains(label.toUpperCase(Locale.ROOT)) || "HDMI".equalsIgnoreCase(label)) {
                next = Math.max(next, result.size() + 1);
                do { label = "HDMI " + next++; } while (labels.contains(label));
            }
            result.add(new Port(port.id, label));
        }
        return result;
    }
}
