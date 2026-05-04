package com.api.tests.orders;

import com.api.framework.client.ResponseValidator;
import com.api.framework.enums.*;
import com.api.framework.model.ApiRequest;
import com.api.framework.model.ApiResponse;
import com.api.framework.utils.FakerUtils;
import com.api.framework.utils.MultiDimensionalDataProvider;
import com.api.tests.BaseTest;
import io.qameta.allure.*;
import lombok.Builder;
import lombok.Data;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Test suite for the Order Management domain.
 */
@Epic("Order Management")
@Feature("Order API")
public class OrderManagementTests extends BaseTest {

    private static final String ORDERS_ENDPOINT      = "/v1/orders";
    private static final String ORDER_BY_ID          = "/v1/orders/{orderId}";
    private static final String ORDER_STATUS         = "/v1/orders/{orderId}/status";
    private static final long   SLA_MS               = 2000;

    // ─── Create order ─────────────────────────────────────────────────────────

    @Test(description = "Create a new order")
    @Story("Order Creation")
    @Severity(SeverityLevel.BLOCKER)
    public void createOrder_shouldReturn201() {
        OrderRequest payload = OrderRequest.builder()
                .customerId(FakerUtils.uuid())
                .items(List.of(
                        OrderRequest.OrderItem.builder()
                                .productId("prod-001")
                                .quantity(2)
                                .build(),
                        OrderRequest.OrderItem.builder()
                                .productId("prod-002")
                                .quantity(1)
                                .build()))
                .shippingAddress(FakerUtils.streetAddress() + ", "
                        + FakerUtils.city() + ", " + FakerUtils.country())
                .build();

        ApiRequest request = ApiRequest.builder()
                .endpoint(ORDERS_ENDPOINT)
                .method("POST")
                .body(payload)
                .build();

        ApiResponse response = apiClient.post(request);

        ResponseValidator.of(response)
                .statusCode(201)
                .responseTimeLessThan(SLA_MS)
                .jsonPathNotNull("$.orderId")
                .jsonPath("$.status", "PENDING")
                .matchesJsonSchema("schemas/order-response-schema.json")
                .validateAll();
    }

    // ─── Order status transition ──────────────────────────────────────────────

    @Test(description = "Update order status from PENDING to CONFIRMED")
    @Story("Order Status")
    @Severity(SeverityLevel.CRITICAL)
    public void updateOrderStatus_shouldReturn200() {
        initContext(AuthType.BEARER_JWT, UserType.ADMIN);
        String orderId = "order-001";

        ApiRequest request = ApiRequest.builder()
                .endpoint(ORDER_STATUS)
                .method("PATCH")
                .pathParam("orderId", orderId)
                .body(new StatusUpdate("CONFIRMED"))
                .build();

        ApiResponse response = apiClient.patch(request);

        ResponseValidator.of(response)
                .statusCode(200)
                .jsonPath("$.status", "CONFIRMED")
                .validateAll();
    }

    // ─── B2B partner order ────────────────────────────────────────────────────

    @Test(description = "B2B partner can place bulk orders with API Key auth")
    @Story("B2B Orders")
    @Severity(SeverityLevel.CRITICAL)
    public void createBulkOrder_b2bPartner_shouldReturn201() {
        initContext(AuthType.API_KEY_HEADER, UserType.B2B_PARTNER);

        ApiRequest request = ApiRequest.builder()
                .endpoint(ORDERS_ENDPOINT)
                .method("POST")
                .body(OrderRequest.builder()
                        .customerId("b2b-customer-001")
                        .items(List.of(
                                OrderRequest.OrderItem.builder()
                                        .productId("prod-bulk-001")
                                        .quantity(100)
                                        .build()))
                        .build())
                .build();

        ApiResponse response = apiClient.post(request);

        ResponseValidator.of(response)
                .statusCodeIn(200, 201)
                .validateAll();
    }

    // ─── Guest cannot place order ─────────────────────────────────────────────

    @Test(description = "Guest user cannot create order")
    @Story("Access Control")
    @Severity(SeverityLevel.NORMAL)
    public void createOrder_guestUser_shouldReturn401() {
        initContext(AuthType.NO_AUTH, UserType.GUEST);

        ApiRequest request = ApiRequest.builder()
                .endpoint(ORDERS_ENDPOINT)
                .method("POST")
                .body(OrderRequest.builder().customerId("guest").build())
                .build();

        ApiResponse response = apiClient.post(request);

        ResponseValidator.of(response)
                .statusCodeIn(401, 403)
                .validateAll();
    }

    // ─── Multi-region orders ──────────────────────────────────────────────────

    @Test(dataProvider = "allRegions",
          dataProviderClass = MultiDimensionalDataProvider.class,
          description = "List orders works in all regions")
    @Story("Multi-Region")
    @Severity(SeverityLevel.CRITICAL)
    public void listOrders_allRegions(Environment env, Region region, Domain domain,
                                      Language lang, UserType user, AuthType auth) {
        initContext(env, region, Domain.ORDER_MANAGEMENT, lang, user, auth);

        ApiRequest request = ApiRequest.builder()
                .endpoint(ORDERS_ENDPOINT)
                .queryParam("page", 0)
                .queryParam("size", 10)
                .build();

        ApiResponse response = apiClient.get(request);

        ResponseValidator.of(response)
                .is2xxSuccessful()
                .responseTimeLessThan(SLA_MS)
                .validateAll();
    }

    // ─── Inner POJOs ─────────────────────────────────────────────────────────

    @Data @Builder
    static class OrderRequest {
        private String            customerId;
        private List<OrderItem>   items;
        private String            shippingAddress;

        @Data @Builder
        static class OrderItem {
            private String productId;
            private int    quantity;
        }
    }

    record StatusUpdate(String status) {}
}
