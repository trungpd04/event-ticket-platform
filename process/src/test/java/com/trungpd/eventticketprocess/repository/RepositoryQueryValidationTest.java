package com.trungpd.eventticketprocess.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class RepositoryQueryValidationTest {

    @Autowired EventRepository eventRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired TicketRepository ticketRepository;
    @Autowired PromotionRepository promotionRepository;
    @Autowired RefreshTokenRepository refreshTokenRepository;
    @Autowired UserRepository userRepository;

    @Test
    void repositoryQueriesShouldBeValid() {
        assertThat(eventRepository).isNotNull();
        assertThat(orderRepository).isNotNull();
        assertThat(ticketRepository).isNotNull();
        assertThat(promotionRepository).isNotNull();
        assertThat(refreshTokenRepository).isNotNull();
        assertThat(userRepository).isNotNull();
    }
}
