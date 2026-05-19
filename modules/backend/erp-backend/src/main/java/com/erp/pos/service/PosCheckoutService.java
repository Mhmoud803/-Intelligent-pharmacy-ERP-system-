package com.erp.pos.service;

import com.erp.pos.dto.CartDTO;
import com.erp.pos.dto.ReceiptResponseDTO;

public interface PosCheckoutService {

    ReceiptResponseDTO checkout(CartDTO cart);
}
