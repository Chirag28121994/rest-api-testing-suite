package com.api.tests.products;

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

/**
 * Test suite for the Product Catalog domain.
 */
@Epic("Product Catalog")
@Feature("Product API")
public class ProductCatalogTests extends BaseTest {

    private static final String PRODUCTS_ENDPOINT     = "/v1/products";
    private static final String PRODUCT_BY_ID         = "/v1/products/{productId}";
    private static final String PRODUCT_SEARCH        = "/v1/products/search";
    private static final long   SLA_MS                = 1500;

    // ─── List products ────────────────────────────────────────────────────────

    @Test(description = "List products with pagination")
    @Story("Product Listing")
    @Severity(SeverityLevel.BLOCKER)
    public void listProducts_shouldReturn200WithPaginatedData() {
        ApiRequest request = ApiRequest.builder()
                .endpoint(PRODUCTS_ENDPOINT)
                .queryParam("page", 0)
                .queryParam("size", 20)
                .queryParam("sort", "name,asc")
                .build();

        ApiResponse response = apiClient.get(request);

        ResponseValidator.of(response)
                .statusCode(200)
                .responseTimeLessThan(SLA_MS)
                .jsonPathNotNull("$.content")
                .jsonPath("$.page", 0)
                .validateAll();
    }

    // ─── Create product ───────────────────────────────────────────────────────

    @Test(description = "Admin can create a product")
    @Story("Product Creation")
    @Severity(SeverityLevel.CRITICAL)
    public void createProduct_asAdmin_shouldReturn201() {
        initContext(AuthType.BEARER_JWT, UserType.ADMIN);

        ProductRequest payload = ProductRequest.builder()
                .name(FakerUtils.productName())
                .description(FakerUtils.sentence())
                .price(FakerUtils.priceDouble())
                .currency("USD")
                .sku("SKU-" + FakerUtils.randomAlpha(8).toUpperCase())
                .stock(FakerUtils.randomInt(1, 500))
                .build();

        ApiRequest request = ApiRequest.builder()
                .endpoint(PRODUCTS_ENDPOINT)
                .method("POST")
                .body(payload)
                .build();

        ApiResponse response = apiClient.post(request);

        ResponseValidator.of(response)
                .statusCode(201)
                .jsonPathNotNull("$.id")
                .jsonPath("$.name", payload.getName())
                .responseTimeLessThan(SLA_MS)
                .matchesJsonSchema("schemas/product-response-schema.json")
                .validateAll();
    }

    // ─── Standard user cannot create ─────────────────────────────────────────

    @Test(description = "Standard user cannot create product – expect 403")
    @Story("Product Creation - Access Control")
    @Severity(SeverityLevel.CRITICAL)
    public void createProduct_asStandardUser_shouldReturn403() {
        initContext(AuthType.BEARER_JWT, UserType.STANDARD);

        ApiRequest request = ApiRequest.builder()
                .endpoint(PRODUCTS_ENDPOINT)
                .method("POST")
                .body(ProductRequest.builder()
                        .name("Unauthorised Product")
                        .price(9.99)
                        .build())
                .build();

        ApiResponse response = apiClient.post(request);

        ResponseValidator.of(response)
                .statusCodeIn(401, 403)
                .validateAll();
    }

    // ─── Search ───────────────────────────────────────────────────────────────

    @Test(description = "Search products by keyword")
    @Story("Product Search")
    @Severity(SeverityLevel.NORMAL)
    public void searchProducts_byKeyword_shouldReturn200() {
        ApiRequest request = ApiRequest.builder()
                .endpoint(PRODUCT_SEARCH)
                .queryParam("q", "laptop")
                .queryParam("minPrice", 100)
                .queryParam("maxPrice", 2000)
                .build();

        ApiResponse response = apiClient.get(request);

        ResponseValidator.of(response)
                .statusCode(200)
                .responseTimeLessThan(SLA_MS)
                .bodyNotEmpty()
                .validateAll();
    }

    // ─── Multi-region smoke ───────────────────────────────────────────────────

    @Test(dataProvider = "smokeMatrix",
          dataProviderClass = MultiDimensionalDataProvider.class,
          description = "Product listing works across environments and regions")
    @Story("Multi-Region Smoke")
    @Severity(SeverityLevel.CRITICAL)
    public void listProducts_smokeMatrix(Environment env, Region region, Domain domain,
                                         Language lang, UserType userType, AuthType authType) {
        initContext(env, region, Domain.PRODUCT_CATALOG, lang, userType, authType);

        ApiRequest request = ApiRequest.builder()
                .endpoint(PRODUCTS_ENDPOINT)
                .queryParam("size", 5)
                .build();

        ApiResponse response = apiClient.get(request);

        ResponseValidator.of(response)
                .is2xxSuccessful()
                .responseTimeLessThan(2000)
                .validateAll();
    }

    // ─── Inner POJO ───────────────────────────────────────────────────────────

    @Data
    @Builder
    static class ProductRequest {
        private String name;
        private String description;
        private double price;
        private String currency;
        private String sku;
        private int    stock;
    }
}
