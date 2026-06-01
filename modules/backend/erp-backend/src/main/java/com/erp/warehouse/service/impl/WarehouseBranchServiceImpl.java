package com.erp.warehouse.service.impl;

import com.erp.inventory.entity.Location;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.exception.NotFoundException;
import com.erp.pos.entity.PointOfSale;
import com.erp.pos.repository.PointOfSaleRepository;
import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;
import com.erp.warehouse.dto.CreateWarehouseBranchRequest;
import com.erp.warehouse.dto.WarehouseBranchDto;
import com.erp.warehouse.service.WarehouseBranchService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class WarehouseBranchServiceImpl implements WarehouseBranchService {

    private final LocationRepository locationRepository;
    private final PointOfSaleRepository pointOfSaleRepository;

    public WarehouseBranchServiceImpl(LocationRepository locationRepository, PointOfSaleRepository pointOfSaleRepository) {
        this.locationRepository = locationRepository;
        this.pointOfSaleRepository = pointOfSaleRepository;
    }

    @Override
    @Transactional
    public WarehouseBranchDto createInventoryBranch(CreateWarehouseBranchRequest request) {
        Location parentWarehouse = locationRepository.findById(request.parentWarehouseId())
                .orElseThrow(() -> new NotFoundException("Parent warehouse not found: " + request.parentWarehouseId()));

        Location location = new Location();
        location.setLocationName(request.name());
        location.setLocationType(LocationType.BRANCH); // Strict Rule 1
        location.setParentLocation(parentWarehouse); // Strict Rule 2
        location.setStatus(LocationStatus.ACTIVE);
        
        Location savedLocation = locationRepository.saveAndFlush(location);

        PointOfSale pos = new PointOfSale();
        pos.setLocationId(savedLocation.getId());
        pos.setName("كاشير - " + request.name());
        pos.setStatus("ACTIVE"); // Strict Rule 3

        PointOfSale savedPos = pointOfSaleRepository.save(pos);

        return new WarehouseBranchDto(
                savedLocation.getId(),
                savedLocation.getLocationName(),
                savedPos.getId(),
                LocalDateTime.now() // or from entity if available
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<WarehouseBranchDto> getBranches(UUID warehouseId) {
        List<Location> branches = locationRepository.findByParentLocation_IdAndLocationType(warehouseId, LocationType.BRANCH);
        
        return branches.stream().map(branch -> {
            List<PointOfSale> posList = pointOfSaleRepository.findByLocationId(branch.getId());
            UUID posId = posList.isEmpty() ? null : posList.get(0).getId();
            
            // Assume creation date logic here or pass null if entity doesn't have it natively without auditing
            return new WarehouseBranchDto(
                    branch.getId(),
                    branch.getLocationName(),
                    posId,
                    null 
            );
        }).collect(Collectors.toList());
    }
}
