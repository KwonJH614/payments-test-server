package com.gbsw.payments.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// 결제 승인 요청 DTO
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentConfirmDto {
  private String paymentKey;     // 토스에서 발급한 결제 키
  private String orderId;        // 주문 ID
  private Long amount;           // 결제 금액
}