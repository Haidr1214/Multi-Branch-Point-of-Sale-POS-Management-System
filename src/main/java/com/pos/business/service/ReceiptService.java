package com.pos.business.service;

import com.pos.model.Sale;

/** Formats customer receipts. */
public interface ReceiptService {
    /** @return a plain text receipt for the sale */
    String generateReceipt(Sale s);
}
