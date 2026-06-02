package com.erp;

import com.erp.warehouse.service.WarehouseFulfillmentService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class TestRunner implements CommandLineRunner {
    private final WarehouseFulfillmentService service;
    public TestRunner(WarehouseFulfillmentService service) { this.service = service; }
    
    @Override
    public void run(String... args) throws Exception {
        if (System.getProperty("RUN_TEST") != null) {
            System.out.println(">>> RUNNING TEST FOR REQUEST 130 <<<");
            try {
                service.manualFulfill(130L);
                System.out.println(">>> SUCCESS! <<<");
            } catch (Exception e) {
                System.out.println(">>> FAILED: " + e.getMessage());
                e.printStackTrace();
            }
            System.exit(0);
        }
    }
}
