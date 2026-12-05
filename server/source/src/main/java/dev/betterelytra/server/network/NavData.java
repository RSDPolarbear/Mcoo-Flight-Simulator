package dev.betterelytra.server.network;

import java.util.ArrayList;
import java.util.List;

public final class NavData {
    public List<Airport> airports = new ArrayList<>();
    public List<Navaid> navaids = new ArrayList<>();

    public static final class Airport {
        public String id;
        public String name;
        public int x;
        public int z;
        public int elevation;
    }

    public static final class Navaid {
        public String id;
        public String name;
        public int x;
        public int z;
        public int altitude;
    }
}
