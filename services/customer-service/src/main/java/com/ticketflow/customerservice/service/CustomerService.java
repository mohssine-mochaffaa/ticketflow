
package com.ticketflow.customerservice.service;

import com.ticketflow.customerservice.dto.CustomerRequest;
import com.ticketflow.customerservice.dto.RegisterRequest;
import com.ticketflow.customerservice.dto.RegisterResponse;
import com.ticketflow.customerservice.entities.Customer;
import com.ticketflow.customerservice.exceptions.CustomerNotFoundException;
import com.ticketflow.customerservice.exceptions.DuplicateEmailException;
import com.ticketflow.customerservice.repos.CustomerRepo;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class CustomerService {

    private final CustomerRepo repo;
    private final RestClient restClient;

    public CustomerService(CustomerRepo repo, RestClient.Builder builder) {
        this.repo = repo;
        this.restClient = builder.build();
    }

    @Value("${keycloak.server-url}")
    private String keycloakUrl;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${keycloak.admin-client-id}")
    private String adminClientId;

    @Value("${keycloak.admin-client-secret}")
    private String adminClientSecret;

    // Keycloak client containing the USER role
    @Value("${keycloak.application-client-id:ticketflow}")
    private String applicationClientId;

    public RegisterResponse register(RegisterRequest request) {

        String userId = null;

        try {
            // 1. Get Keycloak admin access token
            String accessToken = getAdminAccessToken();

            // 2. Prepare Keycloak user representation
            Map<String, Object> user = Map.of(
                    "username", request.username(),
                    "email", request.email(),
                    "enabled", true,
                    "emailVerified", true,
                    "credentials", List.of(
                            Map.of(
                                    "type", "password",
                                    "value", request.password(),
                                    "temporary", false
                            )
                    )
            );

            // 3. Create user in Keycloak
            var response = restClient.post()
                    .uri(keycloakUrl + "/admin/realms/" + realm + "/users")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(user)
                    .retrieve()
                    .toBodilessEntity();

            // 4. Extract created user's ID
            String location = response.getHeaders()
                    .getFirst(HttpHeaders.LOCATION);

            if (location == null || location.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Keycloak did not return the created user ID"
                );
            }

            userId = location.substring(location.lastIndexOf('/') + 1);

            // 5. Find the internal ID of the ticketflow client
            List<?> clients = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/admin/realms/{realm}/clients")
                            .queryParam("clientId", applicationClientId)
                            .build(realm))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(List.class);

            if (clients == null || clients.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Keycloak application client not found: " + applicationClientId
                );
            }

            Map<?, ?> client = (Map<?, ?>) clients.get(0);

            if (client.get("id") == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Keycloak client internal ID is missing"
                );
            }

            String internalClientId = client.get("id").toString();

            // 6. Retrieve the USER client role
            Map<?, ?> userRole = restClient.get()
                    .uri(keycloakUrl + "/admin/realms/" + realm
                            + "/clients/" + internalClientId + "/roles/USER")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(Map.class);

            if (userRole == null || userRole.get("id") == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Client role USER not found in " + applicationClientId
                );
            }

            // 7. Assign USER client role to the created user
            restClient.post()
                    .uri(keycloakUrl + "/admin/realms/" + realm
                            + "/users/" + userId
                            + "/role-mappings/clients/" + internalClientId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(List.of(userRole))
                    .retrieve()
                    .toBodilessEntity();

            // 8. Return successful registration response
            return new RegisterResponse(
                    "Customer registered successfully",
                    request.username(),
                    request.email()
            );

        } catch (RestClientResponseException e) {

            // Duplicate username or email
            if (e.getStatusCode().value() == 409) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Username or email already exists"
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Keycloak registration failed: " + e.getStatusText()
            );
        }
    }

    // Obtain Keycloak admin access token using client credentials
    private String getAdminAccessToken() {

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();

        form.add("grant_type", "client_credentials");
        form.add("client_id", adminClientId);
        form.add("client_secret", adminClientSecret);

        Map<?, ?> response = restClient.post()
                .uri(keycloakUrl + "/realms/" + realm
                        + "/protocol/openid-connect/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);

        if (response == null || response.get("access_token") == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to obtain Keycloak admin token"
            );
        }

        return response.get("access_token").toString();
    }

    // ==========================================
    // Existing Customer CRUD operations
    // ==========================================

    public Customer create(CustomerRequest request) {

        String email = normalize(request.email());

        if (repo.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }

        return repo.save(new Customer(
                request.firstName(),
                request.lastName(),
                email,
                request.phone()
        ));
    }

    @Transactional(readOnly = true)
    public Customer get(Long id) {

        return repo.findById(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public List<Customer> list() {

        return repo.findAll();
    }

    public Customer update(Long id, CustomerRequest request) {

        Customer customer = get(id);
        String email = normalize(request.email());

        if (!customer.getEmail().equals(email) && repo.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }

        customer.update(
                request.firstName(),
                request.lastName(),
                email,
                request.phone()
        );

        return customer;
    }

    public void delete(Long id) {

        repo.delete(get(id));
    }

    private String normalize(String email) {

        return email.trim().toLowerCase();
    }
}
