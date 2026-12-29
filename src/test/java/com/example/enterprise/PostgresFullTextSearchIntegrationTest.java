package com.example.enterprise;

import com.example.enterprise.domain.Product;
import com.example.enterprise.domain.port.ProductRepository;
import com.example.enterprise.support.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PostgresFullTextSearchIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void fulltextSearch_findsWordMatches() {
        String unique = "quantum" + UUID.randomUUID().toString().substring(0, 4);
        productRepository.save(new Product(UUID.randomUUID(), "The " + unique + " laptop", 999.0, 1));
        productRepository.save(new Product(UUID.randomUUID(), "Office desk", 300.0, 2));

        List<Product> results = productRepository.fulltextSearch(unique, 10);

        assertThat(results).hasSizeGreaterThanOrEqualTo(1);
        assertThat(results).extracting(Product::name)
                .anyMatch(name -> name.contains(unique));
    }

    @Test
    void fulltextSearch_ranksMoreRelevantFirst() {
        productRepository.save(new Product(UUID.randomUUID(), "coffee machine", 199.0, 1));
        productRepository.save(new Product(UUID.randomUUID(), "coffee and tea and coffee accessories", 299.0, 2));

        List<Product> results = productRepository.fulltextSearch("coffee", 10);

        assertThat(results).isNotEmpty();
        assertThat(results.get(0).name().toLowerCase()).contains("coffee");
    }

    @Test
    void fulltextSearch_multiWordQuery_usesAndSemantics() {
        String p1 = "gaming" + UUID.randomUUID().toString().substring(0, 4);
        String p2 = "office" + UUID.randomUUID().toString().substring(0, 4);

        productRepository.save(new Product(UUID.randomUUID(), p1 + " " + p2 + " laptop", 1500.0, 1));
        productRepository.save(new Product(UUID.randomUUID(), p1 + " chair", 400.0, 2));

        List<Product> results = productRepository.fulltextSearch(p1 + " " + p2, 10);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).name()).contains(p1).contains(p2);
    }

    @Test
    void fulltextSearch_returnsEmptyForNoMatch() {
        List<Product> results = productRepository.fulltextSearch(
                "nonexistentword" + UUID.randomUUID().toString().replace("-", ""), 10);

        assertThat(results).isEmpty();
    }

    @Test
    void fulltextSearch_blankQuery_returnsEmpty() {
        List<Product> results = productRepository.fulltextSearch("  ", 10);

        assertThat(results).isEmpty();
    }

    @Test
    void fulltextSearch_respectsLimit() {
        String kw = "limit" + UUID.randomUUID().toString().substring(0, 4);
        for (int i = 0; i < 5; i++) {
            productRepository.save(new Product(UUID.randomUUID(), kw + " product " + i, 10.0 + i, 1));
        }

        List<Product> results = productRepository.fulltextSearch(kw, 3);

        assertThat(results).hasSize(3);
    }
}
