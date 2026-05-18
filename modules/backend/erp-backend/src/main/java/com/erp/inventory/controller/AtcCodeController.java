package com.erp.inventory.controller;

import com.erp.inventory.dto.AtcCodeDto;
import com.erp.inventory.entity.AtcCode;
import com.erp.inventory.repository.AtcCodeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/atc-codes")
public class AtcCodeController {

    private final AtcCodeRepository atcCodeRepository;

    public AtcCodeController(AtcCodeRepository atcCodeRepository) {
        this.atcCodeRepository = atcCodeRepository;
    }

    /**
     * Endpoint to search ATC codes for autocomplete dropdowns.
     * Searches by code or name and returns a paginated list to avoid heavy payloads.
     */
    @GetMapping
    public ResponseEntity<Page<AtcCodeDto>> searchAtcCodes(
            @RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size) {
        
        Pageable pageable = PageRequest.of(page, size);
        Page<AtcCode> atcCodePage;
        
        if (query == null || query.trim().isEmpty()) {
            atcCodePage = atcCodeRepository.findAll(pageable);
        } else {
            atcCodePage = atcCodeRepository.searchByCodeOrName(query, pageable);
        }
        
        Page<AtcCodeDto> dtos = atcCodePage.map(atc -> 
            new AtcCodeDto(atc.getId(), atc.getCode(), atc.getName(), atc.getDescription())
        );
        
        return ResponseEntity.ok(dtos);
    }
}
