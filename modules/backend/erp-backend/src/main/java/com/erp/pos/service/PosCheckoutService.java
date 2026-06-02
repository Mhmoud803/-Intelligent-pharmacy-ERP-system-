package com.erp.pos.service;

import com.erp.pos.dto.CartDTO;
import com.erp.pos.dto.ReceiptResponseDTO;
import com.erp.pos.dto.PosInvoiceDTO;
import java.util.List;

public interface PosCheckoutService {

    ReceiptResponseDTO checkout(CartDTO cart);

    List<PosInvoiceDTO> getAllInvoices(java.util.UUID locationId);
}
