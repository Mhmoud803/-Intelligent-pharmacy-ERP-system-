package com.erp.inventory.repository;

import com.erp.common.dto.UUIDLookupDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
public class ProductRepositoryLookupTest {

    @Autowired
    private ProductRepository productRepository;

    @Test
    public void testFindAllLookups() {
        List<UUIDLookupDto> lookups = productRepository.findAllLookups();
        assertNotNull(lookups);
        System.out.println("FOUND LOOKUPS: " + lookups.size());
        if (!lookups.isEmpty()) {
            System.out.println("FIRST LOOKUP: " + lookups.get(0).id() + " - " + lookups.get(0).name());
        }
    }
}
