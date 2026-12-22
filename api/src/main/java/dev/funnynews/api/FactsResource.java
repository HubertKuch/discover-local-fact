package dev.funnynews.api;

import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.sql.SQLException;
import java.util.List;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

@Path("/facts")
@Produces(MediaType.APPLICATION_JSON)
public class FactsResource {

    private static final Logger LOG = Logger.getLogger(FactsResource.class);

    private final FactQuery facts;

    FactsResource(FactQuery facts) {
        this.facts = facts;
    }

    record Facts(List<FactView> facts) {}

    /** {@code code} is stable, clients translate it. */
    record Problem(String code) {}

    /** Coordinates are strings, because a malformed number would otherwise end in 404 instead of 400. */
    @GET
    @RunOnVirtualThread
    public Response find(
            @QueryParam("lat") String lat,
            @QueryParam("lon") String lon,
            @HeaderParam(HttpHeaders.ACCEPT_LANGUAGE) String acceptLanguage)
            throws SQLException {
        var latitude = coordinate(lat, 90);
        var longitude = coordinate(lon, 180);
        if (latitude == null || longitude == null) {
            return Response.status(Response.Status.BAD_REQUEST).entity(new Problem("invalid_coordinates")).build();
        }
        var language = Languages.choose(acceptLanguage);
        return Response.ok(new Facts(facts.find(latitude, longitude, language)))
                .header(HttpHeaders.CONTENT_LANGUAGE, language)
                .header(HttpHeaders.VARY, HttpHeaders.ACCEPT_LANGUAGE)
                .build();
    }

    /** Handled here, because the default handler logs the URL, and the URL holds the user's location. */
    @ServerExceptionMapper
    Response databaseFailed(SQLException e) {
        LOG.error("Could not read facts", e);
        return Response.status(Response.Status.SERVICE_UNAVAILABLE).entity(new Problem("unavailable")).build();
    }

    private static Double coordinate(String value, double limit) {
        if (value == null) {
            return null;
        }
        try {
            var number = Double.parseDouble(value);
            return Math.abs(number) <= limit ? number : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
