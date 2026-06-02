package com.erp;

import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.entity.Batch;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.List;

@Component
public class TestBatchQuery implements CommandLineRunner {
    private final BatchRepository batchRepo;
    public TestBatchQuery(BatchRepository batchRepo) { this.batchRepo = batchRepo; }
    
    @Override
    public void run(String... args) throws Exception {
        if (System.getProperty("RUN_TEST_BATCH") != null) {
            System.out.println(">>> RUNNING BATCH QUERY TEST <<<");
            UUID productId = UUID.fromString("e16e95c6-8a27-429c-b2a5-60c95143d409");
            UUID locationId = UUID.fromString("09f3f0e3-e865-4240-b7c1-12f9c45b0ae3");
            List<Batch> candidates = batchRepo.findByProductIdAndLocationIdAndQuantityGreaterThanOrderByExpiryDateAsc(productId, locationId, 0);
            System.out.println(">>> CANDIDATES FOUND: " + candidates.size() + " <<<");
            System.exit(0);
        }
    }
}
