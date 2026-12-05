package dev.betterelytra.flightplan;

import dev.betterelytra.nav.NavData;

import java.util.ArrayList;
import java.util.List;

/**
 * The new flight plan: departure airport, ordered navaids, arrival airport.
 * References airport/navaid ids so a server can replace the navdata without
 * rewriting saved plans.
 */
public final class RoutePlan {
    public String name = "";
    public String departure;
    public List<String> navaids = new ArrayList<>();
    public String arrival;
    public long createdAt = System.currentTimeMillis();

    public static RoutePlan empty() {
        return new RoutePlan();
    }

    public boolean isComplete() {
        return this.departure != null && !this.departure.isBlank()
                && this.arrival != null && !this.arrival.isBlank()
                && this.navaids != null;
    }

    public boolean referencesValidData(NavData data) {
        if (!this.isComplete() || data == null) {
            return false;
        }
        if (data.airport(this.departure) == null || data.airport(this.arrival) == null) {
            return false;
        }
        for (String navaid : this.navaids) {
            if (data.navaid(navaid) == null) {
                return false;
            }
        }
        return true;
    }

    public String displayName() {
        return this.name == null || this.name.isBlank() ? "未命名计划" : this.name;
    }

    public RoutePlan copy() {
        RoutePlan copy = new RoutePlan();
        copy.name = this.name;
        copy.departure = this.departure;
        copy.navaids = new ArrayList<>(this.navaids);
        copy.arrival = this.arrival;
        copy.createdAt = this.createdAt;
        return copy;
    }
}
