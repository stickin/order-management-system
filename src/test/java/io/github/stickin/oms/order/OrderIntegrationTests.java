package io.github.stickin.oms.order;

import io.github.stickin.oms.TestcontainersConfiguration;
import io.github.stickin.oms.order.controller.OrderController;
import io.github.stickin.oms.order.dto.OrderItemRequest;
import io.github.stickin.oms.order.dto.OrderItemResponse;
import io.github.stickin.oms.order.dto.OrderRequest;
import io.github.stickin.oms.order.dto.OrderResponse;
import io.github.stickin.oms.order.model.OrderStatus;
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
 * HTTP-to-database integration test for {@link OrderController}.
 * <p>
 * Exercises the public REST API against a real PostgreSQL instance provided by
 * {@link TestcontainersConfiguration} and verifies that orders and their items
 * are persisted by reading them back through the API.
 */
@ApplicationModuleTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class OrderIntegrationTests {

    private static final String BASE_PATH = "/api/orders";

    @Autowired
    private RestTestClient restTestClient;

    @Test
    void createsOrderWithItemsAndPersistsItToDatabase() {
        final UUID customerId = UUID.randomUUID();
        final OrderItemRequest firstItem = new OrderItemRequest(UUID.randomUUID(), "Wireless Mouse",
                "SKU-WM-001", new BigDecimal("29.99"), 2);
        final OrderItemRequest secondItem = new OrderItemRequest(UUID.randomUUID(), "Mechanical Keyboard",
                "SKU-MK-002", new BigDecimal("89.50"), 1);
        final OrderRequest request = new OrderRequest(customerId, OrderStatus.PENDING, new BigDecimal("149.48"),
                List.of(firstItem, secondItem));

        final OrderResponse created = create(request);

        assertThat(created.id()).isNotNull();
        assertThat(created.customerId()).isEqualTo(customerId);
        assertThat(created.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(created.totalAmount()).isEqualByComparingTo("149.48");
        assertThat(created.createdAt()).isNotNull();
        assertThat(created.items()).hasSize(2);
        assertOrderItem(created.items().getFirst(), firstItem);
        assertOrderItem(created.items().get(1), secondItem);

        final OrderResponse fetched = findById(created.id());
        assertThat(fetched.id()).isEqualTo(created.id());
        assertThat(fetched.customerId()).isEqualTo(customerId);
        assertThat(fetched.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(fetched.totalAmount()).isEqualByComparingTo("149.48");
        assertThat(fetched.createdAt()).isNotNull();
        assertThat(fetched.items()).hasSize(2);
    }

    @Test
    void listsCreatedOrders() {
        final OrderResponse created = create(new OrderRequest(UUID.randomUUID(), OrderStatus.PENDING,
                new BigDecimal("10.00"), List.of(new OrderItemRequest(UUID.randomUUID(), "Item", "SKU-1",
                        new BigDecimal("10.00"), 1))));

        assertThat(findAll()).extracting(OrderResponse::id).contains(created.id());
    }

    @Test
    void updatesExistingOrderAndReplacesItems() {
        final OrderResponse created = create(new OrderRequest(UUID.randomUUID(), OrderStatus.PENDING,
                new BigDecimal("10.00"), List.of(new OrderItemRequest(UUID.randomUUID(), "Old", "SKU-OLD",
                        new BigDecimal("10.00"), 1))));
        final UUID newCustomerId = UUID.randomUUID();
        final OrderItemRequest newItem = new OrderItemRequest(UUID.randomUUID(), "New", "SKU-NEW",
                new BigDecimal("25.00"), 3);
        final OrderRequest update = new OrderRequest(newCustomerId, OrderStatus.CONFIRMED,
                new BigDecimal("75.00"), List.of(newItem));

        final OrderResponse updated = update(created.id(), update);

        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.customerId()).isEqualTo(newCustomerId);
        assertThat(updated.status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(updated.totalAmount()).isEqualByComparingTo("75.00");
        assertThat(updated.items()).hasSize(1);
        assertOrderItem(updated.items().getFirst(), newItem);

        final OrderResponse fetched = findById(created.id());
        assertThat(fetched.customerId()).isEqualTo(newCustomerId);
        assertThat(fetched.status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(fetched.totalAmount()).isEqualByComparingTo("75.00");
        assertThat(fetched.items()).hasSize(1);
    }

    @Test
    void deletesOrder() {
        final OrderResponse created = create(new OrderRequest(UUID.randomUUID(), OrderStatus.PENDING,
                new BigDecimal("10.00"), List.of()));

        delete(created.id());

        restTestClient.get().uri(BASE_PATH + "/{id}", created.id())
                .exchange()
                .expectStatus().isNotFound();
        assertThat(findAll()).extracting(OrderResponse::id).doesNotContain(created.id());
    }

    @Test
    void returnsNotFoundForUnknownOrder() {
        restTestClient.get().uri(BASE_PATH + "/{id}", UUID.randomUUID())
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void rejectsInvalidOrder() {
        final OrderRequest invalid = new OrderRequest(null, OrderStatus.PENDING, new BigDecimal("10.00"), List.of());

        restTestClient.post().uri(BASE_PATH)
                .body(invalid)
                .exchange()
                .expectStatus().isBadRequest();
    }

    private OrderResponse create(final OrderRequest request) {
        final ResponseSpec response = restTestClient.post().uri(BASE_PATH)
                .body(request)
                .exchange();
        response.expectStatus().isCreated();
        return response.returnResult(OrderResponse.class).getResponseBody();
    }

    private OrderResponse findById(final UUID id) {
        final ResponseSpec response = restTestClient.get().uri(BASE_PATH + "/{id}", id)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(OrderResponse.class).getResponseBody();
    }

    private List<OrderResponse> findAll() {
        final ResponseSpec response = restTestClient.get().uri(BASE_PATH)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(new ParameterizedTypeReference<List<OrderResponse>>() {
        }).getResponseBody();
    }

    private OrderResponse update(final UUID id, final OrderRequest request) {
        final ResponseSpec response = restTestClient.put().uri(BASE_PATH + "/{id}", id)
                .body(request)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(OrderResponse.class).getResponseBody();
    }

    private void delete(final UUID id) {
        restTestClient.delete().uri(BASE_PATH + "/{id}", id)
                .exchange()
                .expectStatus().isNoContent();
    }

    private static void assertOrderItem(final OrderItemResponse actual, final OrderItemRequest expected) {
        assertThat(actual.id()).isNotNull();
        assertThat(actual.productId()).isEqualTo(expected.productId());
        assertThat(actual.productName()).isEqualTo(expected.productName());
        assertThat(actual.sku()).isEqualTo(expected.sku());
        assertThat(actual.unitPrice()).isEqualByComparingTo(expected.unitPrice());
        assertThat(actual.quantity()).isEqualTo(expected.quantity());
    }
}
