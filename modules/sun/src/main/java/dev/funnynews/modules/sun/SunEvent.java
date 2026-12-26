package dev.funnynews.modules.sun;

import io.github.cosinekitty.astronomy.ApsisKind;
import io.github.cosinekitty.astronomy.Astronomy;
import io.github.cosinekitty.astronomy.Body;
import io.github.cosinekitty.astronomy.Time;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** A turning point of the year. It happens at the same moment for the whole Earth. */
record SunEvent(Kind kind, Instant time) {

    enum Kind {
        MARCH_EQUINOX, JUNE_SOLSTICE, SEPTEMBER_EQUINOX, DECEMBER_SOLSTICE,
        /** The Earth is closest to the Sun. */
        PERIHELION,
        /** The Earth is farthest from the Sun. */
        APHELION
    }

    boolean isSolstice() {
        return kind == Kind.JUNE_SOLSTICE || kind == Kind.DECEMBER_SOLSTICE;
    }

    /** Solstices and equinoxes in order, from the year before {@code around} to the year after it. */
    static Stream<SunEvent> seasons(Instant around) {
        int year = around.atOffset(ZoneOffset.UTC).getYear();
        return IntStream.rangeClosed(year - 1, year + 1).mapToObj(Astronomy::seasons).flatMap(seasons -> Stream.of(
                new SunEvent(Kind.MARCH_EQUINOX, instant(seasons.getMarchEquinox())),
                new SunEvent(Kind.JUNE_SOLSTICE, instant(seasons.getJuneSolstice())),
                new SunEvent(Kind.SEPTEMBER_EQUINOX, instant(seasons.getSeptemberEquinox())),
                new SunEvent(Kind.DECEMBER_SOLSTICE, instant(seasons.getDecemberSolstice()))));
    }

    static SunEvent nextPerihelionOrAphelion(Instant after) {
        var apsis = Astronomy.searchPlanetApsis(Body.Earth, Time.fromMillisecondsSince1970(after.toEpochMilli()));
        var kind = apsis.getKind() == ApsisKind.Pericenter ? Kind.PERIHELION : Kind.APHELION;
        return new SunEvent(kind, instant(apsis.getTime()));
    }

    private static Instant instant(Time time) {
        return Instant.ofEpochMilli(time.toMillisecondsSince1970());
    }
}
