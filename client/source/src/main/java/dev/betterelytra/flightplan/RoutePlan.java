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
    /**
     * Optional explicit landing runway/end ids chosen on the chart. Both null means "automatic"
     * (chart/ILS then resolve the end from the route or the current position). Old plans simply
     * miss these fields and stay valid.
     */
    public String arrivalRunwayId;
    public String arrivalEndId;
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

    public boolean hasLandingEnd() {
        return this.arrivalRunwayId != null && !this.arrivalRunwayId.isBlank()
                && this.arrivalEndId != null && !this.arrivalEndId.isBlank();
    }

    public void clearLandingEnd() {
        this.arrivalRunwayId = null;
        this.arrivalEndId = null;
    }

    public RoutePlan copy() {
        RoutePlan copy = new RoutePlan();
        copy.name = this.name;
        copy.departure = this.departure;
        copy.navaids = new ArrayList<>(this.navaids);
        copy.arrival = this.arrival;
        copy.arrivalRunwayId = this.arrivalRunwayId;
        copy.arrivalEndId = this.arrivalEndId;
        copy.createdAt = this.createdAt;
        return copy;
    }
}
