package dev.funnynews.modules.satellites;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import uk.me.g4dpz.satellite.TLE;

/** Orbits of the satellites we show, from the CelesTrak list of objects visible to the naked eye. */
final class Orbits {

    /** The list changes at most every 2 hours, and CelesTrak refuses to send the same data twice. */
    private static final URI SOURCE = URI.create("https://celestrak.org/NORAD/elements/gp.php?GROUP=visual&FORMAT=TLE");

    enum Kind { ISS, ZENIT_ROCKET }

    record Satellite(Kind kind, int launchYear, TLE orbit) {}

    private Orbits() {}

    static List<Satellite> download() throws IOException, InterruptedException {
        try (var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build()) {
            var request = HttpRequest.newBuilder(SOURCE).timeout(Duration.ofSeconds(60)).build();
            var response = http.send(request, BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IOException("CelesTrak answered " + response.statusCode());
            }
            return parse(response.body());
        }
    }

    /** Reads entries of three lines: a name and two lines of numbers. */
    static List<Satellite> parse(String text) throws IOException {
        var lines = text.lines().toList();
        var satellites = new ArrayList<Satellite>();
        for (int i = 0; i + 2 < lines.size(); i += 3) {
            var kind = kind(lines.get(i).strip());
            if (kind != null) {
                var orbit = new TLE(new String[] {lines.get(i), lines.get(i + 1), lines.get(i + 2)});
                satellites.add(new Satellite(kind, launchYear(lines.get(i + 1)), orbit));
            }
        }
        if (satellites.stream().noneMatch(satellite -> satellite.kind() == Kind.ISS)) {
            throw new IOException("The ISS is missing from the CelesTrak list");
        }
        return satellites;
    }

    /** SL-16 is the western name of the Zenit rocket, R/B stands for rocket body. */
    private static Kind kind(String name) {
        return switch (name) {
            case "ISS (ZARYA)" -> Kind.ISS;
            case "SL-16 R/B" -> Kind.ZENIT_ROCKET;
            default -> null;
        };
    }

    private static int launchYear(String line) {
        int year = Integer.parseInt(line.substring(9, 11));
        return year < 57 ? 2000 + year : 1900 + year;
    }
}
