package io.github.stickin.oms.inventory;

import io.github.stickin.oms.TestcontainersConfiguration;
import io.github.stickin.oms.inventory.controller.InventoryController;
import io.github.stickin.oms.inventory.dto.StockItemRequest;
import io.github.stickin.oms.inventory.dto.StockItemResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * HTTP-to-database integration test for {@link InventoryController}.
 * <p>
 * Exercises the public REST API against a real PostgreSQL instance provided by
 * {@link TestcontainersConfiguration} and verifies that changes are persisted by
 * reading them back through the API.
 */
@ApplicationModuleTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class InventoryIntegrationTests {

    private static final String BASE_PATH = "/api/stock-items";

    @Autowired
    private RestTestClient restTestClient;

    @Test
    void createsStockItemAndPersistsItToDatabase() {
        final UUID productId = UUID.randomUUID();
        final StockItemRequest request = new StockItemRequest(productId, 100, 5);

        final StockItemResponse created = create(request);

        assertThat(created.id()).isNotNull();
        assertThat(created.productId()).isEqualTo(productId);
        assertThat(created.availableQuantity()).isEqualTo(100);
        assertThat(created.reservedQuantity()).isEqualTo(5);
        assertThat(findById(created.id())).isEqualTo(created);
    }

    @Test
    void listsCreatedStockItems() {
        final StockItemResponse created = create(new StockItemRequest(UUID.randomUUID(), 10, 0));

        assertThat(findAll()).contains(created);
    }

    @Test
    void updatesExistingStockItem() {
        final UUID productId = UUID.randomUUID();
        final StockItemResponse created = create(new StockItemRequest(productId, 10, 1));
        final StockItemRequest update = new StockItemRequest(productId, 42, 7);

        final StockItemResponse updated = update(created.id(), update);

        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.productId()).isEqualTo(productId);
        assertThat(updated.availableQuantity()).isEqualTo(42);
        assertThat(updated.reservedQuantity()).isEqualTo(7);
        assertThat(findById(created.id())).isEqualTo(updated);
    }

    @Test
    void deletesStockItem() {
        final StockItemResponse created = create(new StockItemRequest(UUID.randomUUID(), 3, 0));

        delete(created.id());

        restTestClient.get().uri(BASE_PATH + "/{id}", created.id())
                .exchange()
                .expectStatus().isNotFound();
        assertThat(findAll()).doesNotContain(created);
    }

    @Test
    void returnsNotFoundForUnknownStockItem() {
        restTestClient.get().uri(BASE_PATH + "/{id}", UUID.randomUUID())
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void rejectsInvalidStockItem() {
        final StockItemRequest invalid = new StockItemRequest(null, 0, 0);

        restTestClient.post().uri(BASE_PATH)
                .body(invalid)
                .exchange()
                .expectStatus().isBadRequest();
    }

    private StockItemResponse create(final StockItemRequest request) {
        final ResponseSpec response = restTestClient.post().uri(BASE_PATH)
                .body(request)
                .exchange();
        response.expectStatus().isCreated();
        return response.returnResult(StockItemResponse.class).getResponseBody();
    }

    private StockItemResponse findById(final UUID id) {
        final ResponseSpec response = restTestClient.get().uri(BASE_PATH + "/{id}", id)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(StockItemResponse.class).getResponseBody();
    }

    private List<StockItemResponse> findAll() {
        final ResponseSpec response = restTestClient.get().uri(BASE_PATH)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(new ParameterizedTypeReference<List<StockItemResponse>>() {
        }).getResponseBody();
    }

    private StockItemResponse update(final UUID id, final StockItemRequest request) {
        final ResponseSpec response = restTestClient.put().uri(BASE_PATH + "/{id}", id)
                .body(request)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(StockItemResponse.class).getResponseBody();
    }

    private void delete(final UUID id) {
        restTestClient.delete().uri(BASE_PATH + "/{id}", id)
                .exchange()
                .expectStatus().isNoContent();
    }
}
