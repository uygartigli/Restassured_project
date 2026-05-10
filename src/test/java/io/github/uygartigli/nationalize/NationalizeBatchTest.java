package io.github.uygartigli.nationalize;

import io.github.uygartigli.nationalize.config.ApiConfig;
import io.github.uygartigli.nationalize.config.TestConfig;
import io.github.uygartigli.nationalize.model.CountryProbability;
import io.github.uygartigli.nationalize.model.NationalizePrediction;
import io.restassured.RestAssured;
import io.restassured.config.DecoderConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.stream.Collectors;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the Nationalize.io Batch endpoint.
 *
 * Endpoint: GET https://api.nationalize.io?name[]=n1&name[]=n2
 * Accepts up to 10 names, returns nationality predictions for each.
 *
 * Happy-path tests use RestAssured for fluent assertions, schema validation,
 * and response model mapping. Error-path tests use Java 11 HttpClient because
 * RestAssured's HTTPBuilder throws before the response body can be captured.
 */
class NationalizeBatchTest {

    private static final int EXPECTED_COUNTRIES_PER_NAME = 5;
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

    @BeforeAll
    static void setup() {
        RestAssured.baseURI = ApiConfig.BASE_URI;
        RestAssured.config = RestAssuredConfig.config()
                .decoderConfig(DecoderConfig.decoderConfig().noContentDecoders());
    }

    @BeforeEach
    void rateLimitGuard() throws InterruptedException {
        Thread.sleep(TestConfig.RATE_LIMIT_DELAY_MS);
    }

    // ───── Happy-path tests ─────

    @Test
    @DisplayName("Single name → 200, valid schema, 5 countries")
    void singleName_returns200WithValidStructure() {
        List<String> names = List.of(TestConfig.SINGLE_NAME);

        Response response = given()
                .queryParam("name[]", TestConfig.SINGLE_NAME)
            .when()
                .get()
            .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath(TestConfig.SCHEMA_PATH))
                .extract().response();

        assertPredictions(response, names);
    }

    @Test
    @DisplayName("10 names → 200, correct order, 5 countries each")
    void tenNames_returns200InOrder() {
        List<String> names = TestConfig.TEN_NAMES;

        Response response = given()
                .queryParam("name[]", (Object[]) names.toArray(new String[0]))
            .when()
                .get()
            .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath(TestConfig.SCHEMA_PATH))
                .extract().response();

        assertPredictions(response, names);
    }

    // ───── Error-path tests ─────

    @Test
    @DisplayName("No names → 422, Missing 'name' parameter")
    void noNames_returns422() throws Exception {
        HttpResponse<String> response = errorGet("");

        assertEquals(422, response.statusCode());
        assertTrue(response.body().contains("Missing 'name' parameter"));
    }

    @Test
    @DisplayName("11 names (over limit) → 422, Invalid 'name' parameter")
    void elevenNames_returns422() throws Exception {
        String query = nameQuery(TestConfig.ELEVEN_NAMES);

        HttpResponse<String> response = errorGet(query);

        assertEquals(422, response.statusCode());
        assertTrue(response.body().contains("Invalid 'name' parameter"));
    }

    // ───── Helpers ─────

    /**
     * Verifies predictions match requested names in order,
     * each with exactly 5 countries and valid probabilities.
     */
    private void assertPredictions(Response response, List<String> expectedNames) {
        List<NationalizePrediction> predictions =
                response.jsonPath().getList("", NationalizePrediction.class);

        assertNotNull(predictions);
        assertEquals(expectedNames.size(), predictions.size(),
                "one prediction per requested name");

        for (int i = 0; i < expectedNames.size(); i++) {
            NationalizePrediction p = predictions.get(i);

            assertEquals(expectedNames.get(i), p.getName(),
                    "name order preserved at index " + i);
            assertTrue(p.getCount() > 0,
                    "count > 0 for " + p.getName());
            assertNotNull(p.getCountry(),
                    "country list not null for " + p.getName());
            assertEquals(EXPECTED_COUNTRIES_PER_NAME, p.getCountry().size(),
                    EXPECTED_COUNTRIES_PER_NAME + " countries for " + p.getName());

            for (CountryProbability cp : p.getCountry()) {
                assertNotNull(cp.getCountryId(), "countryId not null");
                assertTrue(cp.getProbability() > 0 && cp.getProbability() < 1,
                        "probability in (0,1) for " + p.getName());
            }
        }
    }

    /**
     * Java 11 HttpClient GET — returns the full response for any status code.
     * Used for error-path tests because RestAssured's HTTPBuilder throws on 4xx/5xx
     * and discards the response body.
     */
    private static HttpResponse<String> errorGet(String queryString) throws Exception {
        String url = queryString.isEmpty()
                ? ApiConfig.BASE_URI
                : ApiConfig.BASE_URI + "?" + queryString;
        return HTTP_CLIENT.send(
                HttpRequest.newBuilder().uri(URI.create(url)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static String nameQuery(List<String> names) {
        return names.stream()
                .map(n -> "name[]=" + n)
                .collect(Collectors.joining("&"));
    }
}
