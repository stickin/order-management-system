package io.github.stickin.oms.customer;

import io.github.stickin.oms.TestcontainersConfiguration;
import io.github.stickin.oms.customer.controller.CustomerController;
import io.github.stickin.oms.customer.dto.CustomerRequest;
import io.github.stickin.oms.customer.dto.CustomerResponse;
import io.github.stickin.oms.customer.model.CustomerStatus;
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
 * HTTP-to-database integration test for {@link CustomerController}.
 * <p>
 * Exercises the public REST API against a real PostgreSQL instance provided by
 * {@link TestcontainersConfiguration} and verifies that changes are persisted by
 * reading them back through the API.
 */
@ApplicationModuleTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import(TestcontainersConfiguration.class)
class CustomerIntegrationTests {

    private static final String BASE_PATH = "/api/customers";

    @Autowired
    private RestTestClient restTestClient;

    @Test
    void createsCustomerAndPersistsItToDatabase() {
        final CustomerRequest request = new CustomerRequest("John", "Doe", uniqueEmail(), CustomerStatus.ACTIVE);

        final CustomerResponse created = create(request);

        assertThat(created.id()).isNotNull();
        assertThat(created.firstName()).isEqualTo("John");
        assertThat(created.lastName()).isEqualTo("Doe");
        assertThat(created.email()).isEqualTo(request.email());
        assertThat(created.status()).isEqualTo(CustomerStatus.ACTIVE);
        assertThat(findById(created.id())).isEqualTo(created);
    }

    @Test
    void defaultsStatusToActiveWhenNotProvided() {
        final CustomerResponse created = create(new CustomerRequest("Jane", "Doe", uniqueEmail(), null));

        assertThat(created.status()).isEqualTo(CustomerStatus.ACTIVE);
        assertThat(findById(created.id()).status()).isEqualTo(CustomerStatus.ACTIVE);
    }

    @Test
    void listsCreatedCustomers() {
        final CustomerResponse created = create(
                new CustomerRequest("List", "Customer", uniqueEmail(), CustomerStatus.INACTIVE));

        assertThat(findAll()).contains(created);
    }

    @Test
    void updatesExistingCustomer() {
        final CustomerResponse created = create(
                new CustomerRequest("Before", "Update", uniqueEmail(), CustomerStatus.ACTIVE));
        final CustomerRequest update = new CustomerRequest("After", "Updated", uniqueEmail(), CustomerStatus.INACTIVE);

        final CustomerResponse updated = update(created.id(), update);

        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.firstName()).isEqualTo("After");
        assertThat(updated.lastName()).isEqualTo("Updated");
        assertThat(updated.email()).isEqualTo(update.email());
        assertThat(updated.status()).isEqualTo(CustomerStatus.INACTIVE);
        assertThat(findById(created.id())).isEqualTo(updated);
    }

    @Test
    void deletesCustomer() {
        final CustomerResponse created = create(
                new CustomerRequest("To", "Delete", uniqueEmail(), CustomerStatus.ACTIVE));

        delete(created.id());

        restTestClient.get().uri(BASE_PATH + "/{id}", created.id())
                .exchange()
                .expectStatus().isNotFound();
        assertThat(findAll()).doesNotContain(created);
    }

    @Test
    void returnsNotFoundForUnknownCustomer() {
        restTestClient.get().uri(BASE_PATH + "/{id}", UUID.randomUUID())
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void rejectsInvalidCustomer() {
        final CustomerRequest invalid = new CustomerRequest("", "Doe", "not-an-email", CustomerStatus.ACTIVE);

        restTestClient.post().uri(BASE_PATH)
                .body(invalid)
                .exchange()
                .expectStatus().isBadRequest();
    }

    private CustomerResponse create(final CustomerRequest request) {
        final ResponseSpec response = restTestClient.post().uri(BASE_PATH)
                .body(request)
                .exchange();
        response.expectStatus().isCreated();
        return response.returnResult(CustomerResponse.class).getResponseBody();
    }

    private CustomerResponse findById(final UUID id) {
        final ResponseSpec response = restTestClient.get().uri(BASE_PATH + "/{id}", id)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(CustomerResponse.class).getResponseBody();
    }

    private List<CustomerResponse> findAll() {
        final ResponseSpec response = restTestClient.get().uri(BASE_PATH)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(new ParameterizedTypeReference<List<CustomerResponse>>() {
        }).getResponseBody();
    }

    private CustomerResponse update(final UUID id, final CustomerRequest request) {
        final ResponseSpec response = restTestClient.put().uri(BASE_PATH + "/{id}", id)
                .body(request)
                .exchange();
        response.expectStatus().isOk();
        return response.returnResult(CustomerResponse.class).getResponseBody();
    }

    private void delete(final UUID id) {
        restTestClient.delete().uri(BASE_PATH + "/{id}", id)
                .exchange()
                .expectStatus().isNoContent();
    }

    private static String uniqueEmail() {
        return "customer-" + UUID.randomUUID() + "@example.com";
    }
}
