package dev.funnynews.modules.satellites;

import dev.funnynews.fact.Area;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.shredzone.commons.suncalc.SunPosition;
import uk.me.g4dpz.satellite.GroundStationPosition;
import uk.me.g4dpz.satellite.SatPos;
import uk.me.g4dpz.satellite.SatelliteFactory;
import uk.me.g4dpz.satellite.TLE;

/** Finds passes visible to the naked eye: the satellite is high and in sunlight, while it is dark on the ground. */
final class PassFinder {

    private static final Duration STEP = Duration.ofSeconds(20);
    private static final double MIN_ELEVATION = 10;
    private static final double EARTH_RADIUS_KM = 6371;

    private final Map<Area.Box, GroundStationPosition> observers = new HashMap<>();

    PassFinder(List<Area.Box> cells) {
        for (var cell : cells) {
            observers.put(cell, new GroundStationPosition(
                    (cell.south() + cell.north()) / 2, (cell.west() + cell.east()) / 2, 100));
        }
    }

    /** @param maxSunAltitude how dark it has to be, in degrees */
    Map<Area.Box, List<Pass>> find(TLE orbit, Instant from, Instant to, double maxSunAltitude) {
        var satellite = SatelliteFactory.createSatellite(orbit);
        var passes = new HashMap<Area.Box, List<Pass>>();
        var open = new HashMap<Area.Box, Pass>();
        for (var time = from; time.isBefore(to); time = time.plus(STEP)) {
            satellite.calculateSatelliteVectors(Date.from(time));
            boolean lit = isInSunlight(satellite.calculateSatelliteGroundTrack(), time);
            for (var observer : observers.entrySet()) {
                var cell = observer.getKey();
                var position = lit ? satellite.calculateSatPosForGroundStation(observer.getValue()) : null;
                if (position != null && Math.toDegrees(position.getElevation()) >= MIN_ELEVATION
                        && sunAltitude(observer.getValue(), time) <= maxSunAltitude) {
                    open.put(cell, extend(open.get(cell), position, time));
                } else if (open.containsKey(cell)) {
                    passes.computeIfAbsent(cell, key -> new ArrayList<>()).add(open.remove(cell));
                }
            }
        }
        return passes;
    }

    private static Pass extend(Pass pass, SatPos position, Instant time) {
        double azimuth = Math.toDegrees(position.getAzimuth());
        double elevation = Math.toDegrees(position.getElevation());
        return pass == null
                ? new Pass(time, time.plus(STEP), azimuth, azimuth, elevation)
                : new Pass(pass.start(), time.plus(STEP), pass.startAzimuth(), azimuth,
                        Math.max(pass.maxElevation(), elevation));
    }

    /** From above, the horizon is lower, so a satellite sees the Sun longer than the ground below it. */
    private static boolean isInSunlight(SatPos below, Instant time) {
        double horizonDip = Math.toDegrees(Math.acos(EARTH_RADIUS_KM / (EARTH_RADIUS_KM + below.getAltitude())));
        // The library returns 0 to 360 degrees.
        double longitude = Math.IEEEremainder(Math.toDegrees(below.getLongitude()), 360);
        double altitude = SunPosition.compute().on(time)
                .at(Math.toDegrees(below.getLatitude()), longitude)
                .execute().getTrueAltitude();
        return altitude > -horizonDip;
    }

    private static double sunAltitude(GroundStationPosition observer, Instant time) {
        return SunPosition.compute().on(time).at(observer.getLatitude(), observer.getLongitude())
                .execute().getTrueAltitude();
    }
}
