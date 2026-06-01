package com.erp.inventory.service;

import com.erp.inventory.dto.DeficiencyReportDto;

public interface DeficiencyReportService {

    DeficiencyReportDto generateReport(java.util.UUID locationId, int nearExpiryDays);
}
