package io.github.stickin.oms.payment;

import io.github.stickin.oms.TestcontainersConfiguration;
import io.github.stickin.oms.payment.controller.PaymentController;
import io.github.stickin.oms.payment.dto.PaymentRequest;
import io.github.stickin.oms.payment.dto.PaymentResponse;
import io.github.stickin.oms.payment.model.PaymentStatus;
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
 * HTTP-to-database integration test for {@link PaymentController}.
 * <p>
 * Exercises the public REST API against a real PostgreSQL instance provided by
 * {@link TestcontainersConfiguration} and verifies that changes are persisted by
 * reading them back through the API.
 */
@ApplicationModuleTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class PaymentIntegrationTests {

    private static final String BASE_PATH = "/api/payments";

    @Autowired
    private RestTestClient restTestClient;

    @Test
    void createsPaymentAndPersistsItToDatabase() {
        final UUID orderId = UUID.randomUUID();
        final PaymentRequest request = new PaymentRequest(orderId, new BigDecimal("149.48"), PaymentStatus.PENDING,
                "txn-001");

        final PaymentResponse created = create(request);

        assertThat(created.id()).isNotNull();
        assertThat(created.orderId()).isEqualTo(orderId);
        assertThat(created.amount()).isEqualByComparingTo("149.48");
        assertThat(created.status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(created.transactionId()).isEqualTo("txn-001");
        assertThat(created.createdAt()).isNotNull();

        final PaymentResponse fetched = findById(created.id());
        assertThat(fetched.id()).isEqualTo(created.id());
        assertThat(fetched.orderId()).isEqualTo(orderId);
        assertThat(fetched.amount()).isEqualByComparingTo("149.48");
        assertThat(fetched.status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(fetched.transactionId()).isEqualTo("txn-001");
        assertThat(fetched.createdAt()).isNotNull();
    }

    @Test
    void listsCreatedPayments() {
        final PaymentResponse created = create(new PaymentRequest(UUID.randomUUID(), new BigDecimal("10.00"),
                PaymentStatus.PENDING, "txn-list"));

        assertThat(findAll()).extracting(PaymentResponse::id).contains(created.id());
    }

    @Test
    void updatesExistingPayment() {
        final PaymentResponse created = create(new PaymentRequest(UUID.randomUUID(), new BigDecimal("10.00"),
                PaymentStatus.PENDING, "txn-old"));
        final UUID newOrderId = UUID.randomUUID();
        final PaymentRequest update = new PaymentRequest(newOrderId, new BigDecimal("20.00"),
                PaymentStatus.COMPLETED, "txn-new");

        final PaymentResponse updated = update(created.id(), update);

        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.orderId()).isEqualTo(newOrderId);
        assertThat(updated.amount()).isEqualByComparingTo("20.00");
        assertThat(updated.status()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(updated.transactionId()).isEqualTo("txn-new");

        final PaymentResponse fetched = findById(created.id());
        assertThat(fetched.orderId()).isEqualTo(newOrderId);
        assertThat(fetched.amount()).isEqualByComparingTo("20.00");
        assertThat(fetched.status()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(fetched.transactionId()).isEqualTo("txn-new");
    }

    @Test
    void deletesPayment() {
        final PaymentResponse created = create(new PaymentRequest(UUID.randomUUID(), new BigDecimal("10.00"),
                PaymentStatus.PENDING, "txn-delete"));

        delete(created.id());

        restTestClient.get().uri(BASE_PATH + "/{id}", created.id())
                .exchange()
                .expectStatus().isNotFound();
        assertThat(findAll()).extracting(PaymentResponse::id).doesNotContain(created.id());
    }

    @Test
    void returnsNotFoundForUnknownPayment() {
        restTestClient.get().uri(BASE_PATH + "/{id}", UUID.randomUUID())
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void rejectsInvalidPayment() {
        final PaymentRequest invalid = new PaymentRequest(null, new BigDecimal("10.00"), PaymentStatus.PENDING,
                "txn-invalid");

        restTestClient.post().uri(BASE_PATH)
                .body(invalid)
                .exchange()
                .expectStatus().isBadRequest();
    }

    private PaymentResponse create(final PaymentRequest request) {
        final ResponseSpec response = restTestClient.post().uri(BASE_PATH)
                .body(request)
                .exchange();
        response.expectStatus().isCreated();
        return response.returnResult(PaymentResponse.class).getResponseBody();
    }

    private PaymentResponse findById(final UUID id) {
        final ResponseSpec response = restTestClient.get().uri(BASE_PATH + "/{id}", id)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(PaymentResponse.class).getResponseBody();
    }

    private List<PaymentResponse> findAll() {
        final ResponseSpec response = restTestClient.get().uri(BASE_PATH)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(new ParameterizedTypeReference<List<PaymentResponse>>() {
        }).getResponseBody();
    }

    private PaymentResponse update(final UUID id, final PaymentRequest request) {
        final ResponseSpec response = restTestClient.put().uri(BASE_PATH + "/{id}", id)
                .body(request)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(PaymentResponse.class).getResponseBody();
    }

    private void delete(final UUID id) {
        restTestClient.delete().uri(BASE_PATH + "/{id}", id)
                .exchange()
                .expectStatus().isNoContent();
    }
}
