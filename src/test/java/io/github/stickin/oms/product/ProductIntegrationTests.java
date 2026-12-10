package io.github.stickin.oms.product;

import io.github.stickin.oms.TestcontainersConfiguration;
import io.github.stickin.oms.product.controller.ProductController;
import io.github.stickin.oms.product.dto.ProductRequest;
import io.github.stickin.oms.product.dto.ProductResponse;
import io.github.stickin.oms.product.model.ProductStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * HTTP-to-database integration test for {@link ProductController}.
 * <p>
 * Exercises the public REST API against a real PostgreSQL instance provided by
 * {@link TestcontainersConfiguration} and verifies that changes are persisted by
 * reading them back through the API.
 */
@ApplicationModuleTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class ProductIntegrationTests {

    private static final String BASE_PATH = "/api/products";

    @Autowired
    private RestTestClient restTestClient;

    @Test
    void createsProductAndPersistsItToDatabase() {
        final ProductRequest request = new ProductRequest("Wireless Mouse", new BigDecimal("29.99"), uniqueSku(),
                ProductStatus.ACTIVE);

        final ProductResponse created = create(request);

        assertThat(created.id()).isNotNull();
        assertThat(created.name()).isEqualTo("Wireless Mouse");
        assertThat(created.price()).isEqualByComparingTo("29.99");
        assertThat(created.sku()).isEqualTo(request.sku());
        assertThat(created.status()).isEqualTo(ProductStatus.ACTIVE);
        assertThat(findById(created.id())).isEqualTo(created);
    }

    @Test
    void defaultsStatusToActiveWhenNotProvided() {
        final ProductResponse created = create(
                new ProductRequest("Laptop Stand", new BigDecimal("35.00"), uniqueSku(), null));

        assertThat(created.status()).isEqualTo(ProductStatus.ACTIVE);
        assertThat(findById(created.id()).status()).isEqualTo(ProductStatus.ACTIVE);
    }

    @Test
    void listsCreatedProducts() {
        final ProductResponse created = create(
                new ProductRequest("Webcam HD", new BigDecimal("59.99"), uniqueSku(), ProductStatus.INACTIVE));

        assertThat(findAll()).contains(created);
    }

    @Test
    void updatesExistingProduct() {
        final ProductResponse created = create(
                new ProductRequest("Before", new BigDecimal("10.00"), uniqueSku(), ProductStatus.ACTIVE));
        final ProductRequest update = new ProductRequest("After", new BigDecimal("19.99"), uniqueSku(),
                ProductStatus.INACTIVE);

        final ProductResponse updated = update(created.id(), update);

        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.name()).isEqualTo("After");
        assertThat(updated.price()).isEqualByComparingTo("19.99");
        assertThat(updated.sku()).isEqualTo(update.sku());
        assertThat(updated.status()).isEqualTo(ProductStatus.INACTIVE);
        assertThat(findById(created.id())).isEqualTo(updated);
    }

    @Test
    void deletesProduct() {
        final ProductResponse created = create(
                new ProductRequest("To Delete", new BigDecimal("5.00"), uniqueSku(), ProductStatus.ACTIVE));

        delete(created.id());

        restTestClient.get().uri(BASE_PATH + "/{id}", created.id())
                .exchange()
                .expectStatus().isNotFound();
        assertThat(findAll()).doesNotContain(created);
    }

    @Test
    void returnsNotFoundForUnknownProduct() {
        restTestClient.get().uri(BASE_PATH + "/{id}", UUID.randomUUID())
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void rejectsInvalidProduct() {
        final ProductRequest invalid = new ProductRequest("", new BigDecimal("-1.00"), uniqueSku(),
                ProductStatus.ACTIVE);

        restTestClient.post().uri(BASE_PATH)
                .body(invalid)
                .exchange()
                .expectStatus().isBadRequest();
    }

    private ProductResponse create(final ProductRequest request) {
        final ResponseSpec response = restTestClient.post().uri(BASE_PATH)
                .body(request)
                .exchange();
        response.expectStatus().isCreated();
        return response.returnResult(ProductResponse.class).getResponseBody();
    }

    private ProductResponse findById(final UUID id) {
        final ResponseSpec response = restTestClient.get().uri(BASE_PATH + "/{id}", id)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(ProductResponse.class).getResponseBody();
    }

    private List<ProductResponse> findAll() {
        final ResponseSpec response = restTestClient.get().uri(BASE_PATH)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(new ParameterizedTypeReference<List<ProductResponse>>() {
        }).getResponseBody();
    }

    private ProductResponse update(final UUID id, final ProductRequest request) {
        final ResponseSpec response = restTestClient.put().uri(BASE_PATH + "/{id}", id)
                .body(request)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(ProductResponse.class).getResponseBody();
    }

    private void delete(final UUID id) {
        restTestClient.delete().uri(BASE_PATH + "/{id}", id)
                .exchange()
                .expectStatus().isNoContent();
    }

    private static String uniqueSku() {
        return "SKU-" + UUID.randomUUID();
    }
}
