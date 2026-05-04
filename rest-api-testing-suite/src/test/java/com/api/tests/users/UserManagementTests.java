package com.api.tests.users;

import com.api.framework.client.ResponseValidator;
import com.api.framework.enums.*;
import com.api.framework.model.ApiRequest;
import com.api.framework.model.ApiResponse;
import com.api.framework.report.AllureManager;
import com.api.framework.utils.FakerUtils;
import com.api.framework.utils.MultiDimensionalDataProvider;
import com.api.tests.BaseTest;
import io.qameta.allure.*;
import org.testng.annotations.Test;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Test suite for the User Management domain.
 *
 * <p>Covers:
 * <ul>
 *   <li>CRUD operations</li>
 *   <li>Multi-region parallel tests</li>
 *   <li>Multi-language content negotiation</li>
 *   <li>Multi-auth / multi-user access control</li>
 *   <li>Virtual-thread concurrent user creation</li>
 *   <li>Schema validation</li>
 *   <li>SLA / response-time checks</li>
 * </ul>
 */
@Epic("User Management")
@Feature("User API")
public class UserManagementTests extends BaseTest {

    private static final String USERS_ENDPOINT       = "/v1/users";
    private static final String USER_BY_ID_ENDPOINT  = "/v1/users/{userId}";
    private static final long   SLA_MS               = 2000;

    // ─── CRUD ─────────────────────────────────────────────────────────────────

    @Test(description = "Create a new user successfully")
    @Story("User Creation")
    @Severity(SeverityLevel.BLOCKER)
    public void createUser_shouldReturn201() {
        AllureManager.step("Build create-user request payload");
        CreateUserRequest payload = buildCreateUserRequest();

        AllureManager.attachRequestBody("CreateUser", payload.toString());

        ApiRequest request = ApiRequest.builder()
                .endpoint(USERS_ENDPOINT)
                .method("POST")
                .body(payload)
                .build();

        AllureManager.step("POST /v1/users");
        ApiResponse response = apiClient.post(request);

        AllureManager.attachResponse(response);

        ResponseValidator.of(response)
                .statusCode(201)
                .responseTimeLessThan(SLA_MS)
                .bodyNotEmpty()
                .jsonPathNotNull("$.id")
                .jsonPath("$.email", payload.getEmail())
                .jsonPath("$.status", "ACTIVE")
                .matchesJsonSchema("schemas/user-response-schema.json")
                .validateAll();
    }

    @Test(description = "Get user by ID")
    @Story("User Retrieval")
    @Severity(SeverityLevel.CRITICAL)
    public void getUserById_shouldReturn200() {
        String userId = "test-user-001";

        ApiRequest request = ApiRequest.builder()
                .endpoint(USER_BY_ID_ENDPOINT)
                .pathParam("userId", userId)
                .build();

        ApiResponse response = apiClient.get(request);

        ResponseValidator.of(response)
                .statusCode(200)
                .responseTimeLessThan(SLA_MS)
                .jsonPathNotNull("$.id")
                .validateAll();
    }

    @Test(description = "Update user with PUT")
    @Story("User Update")
    @Severity(SeverityLevel.NORMAL)
    public void updateUser_shouldReturn200() {
        String userId = "test-user-001";
        CreateUserRequest update = buildCreateUserRequest();

        ApiRequest request = ApiRequest.builder()
                .endpoint(USER_BY_ID_ENDPOINT)
                .method("PUT")
                .pathParam("userId", userId)
                .body(update)
                .build();

        ApiResponse response = apiClient.put(request);

        ResponseValidator.of(response)
                .statusCode(200)
                .responseTimeLessThan(SLA_MS)
                .validateAll();
    }

    @Test(description = "Delete user – admin only")
    @Story("User Deletion")
    @Severity(SeverityLevel.CRITICAL)
    public void deleteUser_asAdmin_shouldReturn204() {
        initContext(AuthType.BEARER_JWT, UserType.ADMIN);
        String userId = "test-user-delete-001";

        ApiRequest request = ApiRequest.builder()
                .endpoint(USER_BY_ID_ENDPOINT)
                .method("DELETE")
                .pathParam("userId", userId)
                .build();

        ApiResponse response = apiClient.delete(request);

        ResponseValidator.of(response)
                .statusCode(204)
                .validateAll();
    }

    @Test(description = "Get non-existent user returns 404")
    @Story("User Retrieval - Negative")
    @Severity(SeverityLevel.NORMAL)
    public void getUserById_notFound_shouldReturn404() {
        ApiRequest request = ApiRequest.builder()
                .endpoint(USER_BY_ID_ENDPOINT)
                .pathParam("userId", "non-existent-id-xyz")
                .build();

        ApiResponse response = apiClient.get(request);

        ResponseValidator.of(response)
                .statusCode(404)
                .jsonPathNotNull("$.message")
                .validateAll();
    }

    // ─── Multi-region (Data Provider) ────────────────────────────────────────

    @Test(dataProvider = "allRegions",
          dataProviderClass = MultiDimensionalDataProvider.class,
          description = "Create user works across all regions")
    @Story("Multi-Region")
    @Severity(SeverityLevel.CRITICAL)
    public void createUser_allRegions(Environment env, Region region, Domain domain,
                                      Language lang, UserType user, AuthType auth) {
        initContext(env, region, domain, lang, user, auth);

        ApiRequest request = ApiRequest.builder()
                .endpoint(USERS_ENDPOINT)
                .method("POST")
                .body(buildCreateUserRequest())
                .build();

        ApiResponse response = apiClient.post(request);

        ResponseValidator.of(response)
                .statusCode(201)
                .responseTimeLessThan(SLA_MS)
                .validateAll();
    }

    // ─── Multi-language ──────────────────────────────────────────────────────

    @Test(dataProvider = "allLanguages",
          dataProviderClass = MultiDimensionalDataProvider.class,
          description = "API responds correctly for all Accept-Language values")
    @Story("Multi-Language")
    @Severity(SeverityLevel.NORMAL)
    public void listUsers_allLanguages(Language lang) {
        initContext(lang);

        ApiRequest request = ApiRequest.builder()
                .endpoint(USERS_ENDPOINT)
                .queryParam("page", 0)
                .queryParam("size", 10)
                .build();

        ApiResponse response = apiClient.get(request);

        ResponseValidator.of(response)
                .statusCode(200)
                .responseTimeLessThan(SLA_MS)
                .bodyNotEmpty()
                .validateAll();
    }

    // ─── Multi-auth ───────────────────────────────────────────────────────────

    @Test(dataProvider = "allAuthTypes",
          dataProviderClass = MultiDimensionalDataProvider.class,
          description = "Verify each auth mechanism grants appropriate access")
    @Story("Multi-Auth")
    @Severity(SeverityLevel.BLOCKER)
    public void listUsers_allAuthTypes(AuthType authType, UserType userType) {
        initContext(authType, userType);

        ApiRequest request = ApiRequest.builder()
                .endpoint(USERS_ENDPOINT)
                .build();

        ApiResponse response = apiClient.get(request);

        // Guest gets 401/403; others get 200
        int expectedStatus = (userType == UserType.GUEST) ? 401 : 200;
        ResponseValidator.of(response)
                .statusCode(expectedStatus)
                .validateAll();
    }

    // ─── Multi-user type ─────────────────────────────────────────────────────

    @Test(dataProvider = "allUserTypes",
          dataProviderClass = MultiDimensionalDataProvider.class,
          description = "Read-only users cannot create new users")
    @Story("Access Control")
    @Severity(SeverityLevel.CRITICAL)
    public void createUser_readOnlyUser_shouldReturn403(UserType userType) {
        initContext(AuthType.BEARER_JWT, userType);

        ApiRequest request = ApiRequest.builder()
                .endpoint(USERS_ENDPOINT)
                .method("POST")
                .body(buildCreateUserRequest())
                .build();

        ApiResponse response = apiClient.post(request);

        if (userType == UserType.READ_ONLY || userType == UserType.GUEST) {
            ResponseValidator.of(response)
                    .statusCodeIn(401, 403)
                    .validateAll();
        } else {
            ResponseValidator.of(response)
                    .statusCodeIn(200, 201)
                    .validateAll();
        }
    }

    // ─── Virtual thread parallel creation ────────────────────────────────────

    @Test(description = "Create 20 users concurrently using Java 21 virtual threads")
    @Story("Concurrent Requests")
    @Severity(SeverityLevel.NORMAL)
    public void createUsers_concurrent_virtualThreads() {
        int count = 20;
        AllureManager.step("Building " + count + " unique user payloads"); //

        List<ApiRequest> requests = IntStream.range(0, count)
                .mapToObj(i -> ApiRequest.builder()
                        .endpoint(USERS_ENDPOINT)
                        .method("POST")
                        .body(buildCreateUserRequest())
                        .build())
                .toList();

        AllureManager.step("Submitting all requests via virtual threads");
        // This call now safely propagates the Allure UUID to all 20 threads
        List<ApiResponse> responses = vtClient.executeParallel(requests);
        AllureManager.step("Asserting all " + count + " responses");
        responses.forEach(resp ->
                ResponseValidator.of(resp)
                        .statusCodeIn(200, 201)
                        .responseTimeLessThan(SLA_MS)
                        .validateAll());
    }

    // ─── Retry ────────────────────────────────────────────────────────────────

    @Test(description = "Retry on 503 – service temporarily unavailable")
    @Story("Resilience")
    @Severity(SeverityLevel.NORMAL)
    public void getUserById_withRetry_shouldSucceedEventually() {
        ApiRequest request = ApiRequest.builder()
                .endpoint(USER_BY_ID_ENDPOINT)
                .pathParam("userId", "test-user-retry")
                .build();

        // RetryableApiClient retries on 503 up to 3× with exponential back-off
        ApiResponse response = retryClient.get(request);

        ResponseValidator.of(response)
                .statusCodeIn(200, 404) // either is a valid non-transient response
                .validateAll();
    }

    // ─── Full regression matrix ──────────────────────────────────────────────

    @Test(dataProvider = "regressionMatrix",
          dataProviderClass = MultiDimensionalDataProvider.class,
          description = "Full regression: list users across env × region × domain × lang × user × auth")
    @Story("Full Regression Matrix")
    @Severity(SeverityLevel.NORMAL)
    public void listUsers_fullMatrix(Environment env, Region region, Domain domain,
                                     Language lang, UserType userType, AuthType authType) {
        initContext(env, region, domain, lang, userType, authType);

        ApiRequest request = ApiRequest.builder()
                .endpoint(USERS_ENDPOINT)
                .queryParam("page", 0)
                .queryParam("size", 5)
                .build();

        ApiResponse response = apiClient.get(request);

        ResponseValidator.of(response)
                .is2xxSuccessful()
                .responseTimeLessThan(3000)
                .validateAll();
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private CreateUserRequest buildCreateUserRequest() {
        return CreateUserRequest.builder()
                .firstName(FakerUtils.firstName())
                .lastName(FakerUtils.lastName())
                .email(FakerUtils.email())
                .phone(FakerUtils.phone())
                .username(FakerUtils.username())
                .password(FakerUtils.password())
                .role("USER")
                .address(CreateUserRequest.Address.builder()
                        .street(FakerUtils.streetAddress())
                        .city(FakerUtils.city())
                        .country(FakerUtils.country())
                        .zipCode(FakerUtils.zipCode())
                        .build())
                .build();
    }
}
