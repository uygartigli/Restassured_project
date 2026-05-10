# Nationalize.io Batch API Test Suite

Automated API tests for the [Nationalize.io](https://nationalize.io/) **Batch Usage** endpoint, which predicts a person's nationality based on their name.

## Prerequisites

- **Java 11** or higher
- **Maven 3.6+**

## How to Run

```bash
mvn test
```

Test results are printed to the console and saved under `target/surefire-reports/`.

## Project Structure

```
src/test/
├── java/io/github/uygartigli/nationalize/
│   ├── config/
│   │   ├── ApiConfig.java             # Base API URI
│   │   └── TestConfig.java            # Loads test inputs from properties file
│   ├── model/
│   │   ├── NationalizePrediction.java # Response model (name, count, countries)
│   │   └── CountryProbability.java    # Nested model (country_id, probability)
│   └── NationalizeBatchTest.java      # All test cases
└── resources/
    ├── test-config.properties         # Externalized test data
    └── schema/
        └── nationalize-batch-response-schema.json
```

### Design Decisions

- **Test inputs are externalized** in `test-config.properties` so that test data can be changed without modifying code.
- **Response model mapping** via Jackson POJOs (`NationalizePrediction`, `CountryProbability`) instead of parsing JSON strings manually.
- **JSON Schema validation** is used to verify the overall response structure. The schema file was created manually based on the example response shown in the API documentation.
- **Happy-path tests** use RestAssured's fluent API for status code assertions, schema validation, and model extraction.
- **Error-path tests** use Java 11's built-in `HttpClient` because RestAssured's internal HTTPBuilder throws an exception on 4xx/5xx status codes and discards the response body, preventing assertions on the error message.
- **Java naming conventions** are followed in model classes. JSON field names like `country_id` are mapped to camelCase (`countryId`) using `@JsonProperty`.
- A **configurable delay** between tests (`test.rateLimitDelayMs` in config) acts as a rate-limit guard for the free-tier API. Set to `1000` ms by default; can be set to `0` when running with a paid API key or in CI.

## Test Cases

| # | Test | Input | Expected Status | Expected Behavior |
|---|------|-------|:---:|---|
| 1 | `singleName_returns200WithValidStructure` | 1 name | 200 | Valid schema, 5 country predictions |
| 2 | `tenNames_returns200InOrder` | 10 names (max allowed) | 200 | 10 predictions in request order, 5 countries each |
| 3 | `noNames_returns422` | No `name[]` param | 422 | `"Missing 'name' parameter"` |
| 4 | `elevenNames_returns422` | 11 names (over limit) | 422 | `"Invalid 'name' parameter"` |

### Test Design Approach

The positive and negative test cases were designed using **two-point Boundary Value Analysis (BVA)**, a black-box testing technique. The batch endpoint accepts 1 to 10 names, so the boundary values are:

- **Valid boundary:** 1 name (lower bound), 10 names (upper bound) — both tested as happy-path cases.
- **Invalid boundary:** 0 names (below lower bound), 11 names (above upper bound) — both tested as error cases returning 422.

This technique fits well here because the API has a clearly defined valid input range.

## Scenarios Not Covered (and Why)

### 422 Invalid Name (e.g. Numeric Input)
The API accepts numeric strings like `"12345"` as valid names and returns 200 with predictions, rather than rejecting them with 422. Since the API does not perform input format validation on the name value itself, this scenario cannot be tested as a negative case with the current API behavior.

### 401 Invalid API Key
The API silently ignores unrecognized API keys and returns a normal 200 response — it only validates keys that belong to an actual subscription. Since triggering a `401` requires a real (then-revoked) paid API key, this scenario cannot be tested with the free tier.

### 429 Too Many Requests
No test case was written for the `429` rate-limiting response. Triggering it requires sending a large volume of requests in a short time, and the free-tier API has a strict daily request limit. This would make the test unreliable and environment-dependent.

### 402 Payment Required
The `402` status code applies when a paid-tier feature is accessed without a valid subscription. Testing this requires an actual account setup, which is outside the scope of this project.

## Libraries Used

| Library | Purpose |
|---|---|
| [RestAssured 5.4.0](https://rest-assured.io/) | REST API testing with fluent assertions |
| [RestAssured JSON Schema Validator](https://github.com/rest-assured/rest-assured/wiki/Usage#json-schema-validation) | Validate response structure against JSON schema |
| [JUnit 5.10.1](https://junit.org/junit5/) | Test framework |
| [Jackson 2.16.1](https://github.com/FasterXML/jackson) | JSON-to-POJO model mapping |
| Java 11 HttpClient | Standard library HTTP client for error-path tests |
