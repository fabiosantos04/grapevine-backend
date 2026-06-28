package com.grapevine.backend.purchase.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PayPurchaseRequest {

    private String paymentProofUrl;
}