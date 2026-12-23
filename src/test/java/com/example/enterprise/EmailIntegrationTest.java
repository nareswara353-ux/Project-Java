package com.example.enterprise;

import com.example.enterprise.application.port.EmailService;
import com.example.enterprise.domain.email.EmailMessage;
import com.example.enterprise.interfaces.rest.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EmailIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @MockitoBean
    private EmailService emailService;

    @Test
    void register_shouldTriggerWelcomeEmail() {
        String username = "emailtest-" + UUID.randomUUID();

        ResponseEntity<String> res = restTemplate.postForEntity(
                "/api/auth/register",
                new RegisterRequest(username, "password123", null),
                String.class);

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        await().atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {
                    ArgumentCaptor<EmailMessage> captor = ArgumentCaptor.forClass(EmailMessage.class);
                    verify(emailService, atLeastOnce()).send(captor.capture());

                    boolean welcomeFound = captor.getAllValues().stream()
                            .anyMatch(m -> m.subject().contains("Welcome")
                                    && m.to().contains(username));
                    assertThat(welcomeFound).isTrue();
                });
    }
}
