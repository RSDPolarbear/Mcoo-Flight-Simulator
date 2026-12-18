package dev.betterelytra.nav;

import java.util.ArrayList;
import java.util.List;

/**
 * Airport / navaid database. Kept as plain Gson-friendly classes so the same JSON
 * can be edited by hand and loaded on either side.
 */
public final class NavData {
    public List<Airport> airports = new ArrayList<>();
    public List<Navaid> navaids = new ArrayList<>();

    public static NavData empty() {
        return new NavData();
    }

    public Airport airport(String id) {
        if (id == null) {
            return null;
        }
        for (Airport airport : this.airports) {
            if (airport != null && id.equals(airport.id)) {
                return airport;
            }
        }
        return null;
    }

    public Navaid navaid(String id) {
        if (id == null) {
            return null;
        }
        for (Navaid navaid : this.navaids) {
            if (navaid != null && id.equals(navaid.id)) {
                return navaid;
            }
        }
        return null;
    }

    public static final class Airport {
        public String id;
        public String name;
        public int x;
        public int z;
        public int elevation;
        /** 0..1, used by FA when the plan is in TAKEOFF phase. */
        public float takeoffThrust = 1.0f;
        /** 0..1, used by FA when the plan is in LANDING phase. */
        public float landingThrust = 0.0f;
        /** Approach target speed in m/s; 0 or missing falls back to 15. */
        public int approachSpeed = 15;
        /**
         * Legacy single-runway definition, kept only so old navdata can be parsed. The normaliser
         * moves it into {@link #runways} and clears this field; new code must only read runways.
         */
        public Runway runway;
        /**
         * 0..N runways. Each runway normally carries two ends, but legacy files may contain one
         * runway with only a heading.
         */
        public List<Runway> runways = new ArrayList<>();

        public Airport() {
        }

        public Airport(String id, String name, int x, int z, int elevation) {
            this.id = id;
            this.name = name;
            this.x = x;
            this.z = z;
            this.elevation = elevation;
        }

        public String displayName() {
            return this.name == null || this.name.isBlank() ? this.id : this.name;
        }

        /** Approach speed in m/s with the legacy/absent-value fallback. */
        public int approachSpeedOrDefault() {
            return this.approachSpeed > 0 ? this.approachSpeed : 15;
        }
    }

    public static final class Runway {
        /** Stable id within the airport, referenced by saved plans; generated when missing. */
        public String id;
        /** Optional display name, e.g. {@code 09/27}. */
        public String name;
        /** Legacy single-end approach course in degrees; used when {@link #ends} is empty. */
        public int heading;
        /** Recorded value only: the ILS glideslope is fixed at 3 degrees in this release. */
        public float glideslope = 3.0f;
        public int decisionHeight = 10;
        /** One entry per runway end/threshold. Takes priority over the legacy heading. */
        public List<End> ends = new ArrayList<>();

        public Runway() {
        }

        public Runway(int heading, float glideslope, int decisionHeight) {
            this.heading = heading;
            this.glideslope = glideslope;
            this.decisionHeight = decisionHeight;
        }

        public String displayName() {
            if (this.name != null && !this.name.isBlank()) {
                return this.name.trim();
            }
            if (this.id != null && !this.id.isBlank()) {
                return this.id.trim();
            }
            return "跑道";
        }
    }

    public static final class End {
        /** Stable id within the runway, referenced by saved plans; generated when missing. */
        public String id;
        public String name;
        public int x;
        public int z;
        public int elevation;
        /** Approach course toward this threshold; null lets the client derive it from the other end. */
        public Integer heading;
        /** Navaid id appended as the final plan waypoint when the chart picks this end. */
        public String approachNavaid;

        public End() {
        }

        public End(String name, int x, int z, int elevation, Integer heading) {
            this.name = name;
            this.x = x;
            this.z = z;
            this.elevation = elevation;
            this.heading = heading;
        }

        public String displayName() {
            return this.name == null || this.name.isBlank() ? "跑道端" : this.name;
        }
    }

    public static final class Navaid {
        public String id;
        public String name;
        public int x;
        public int z;
        public int altitude;

        public Navaid() {
        }

        public Navaid(String id, String name, int x, int z, int altitude) {
            this.id = id;
            this.name = name;
            this.x = x;
            this.z = z;
            this.altitude = altitude;
        }

        public String displayName() {
            return this.name == null || this.name.isBlank() ? this.id : this.name;
        }
    }
}
