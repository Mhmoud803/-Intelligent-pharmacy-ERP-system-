package com.erp.inventory.service;

import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;

public interface DataSeederService {
    void seedProductsFromCsv(MultipartFile file) throws IOException;
}
