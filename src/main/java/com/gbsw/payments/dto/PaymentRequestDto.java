package com.gbsw.payments.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// 결제 요청 DTO
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequestDto {
  private String orderId;        // 주문 ID (고유값)
  private String orderName;      // 주문명
  private Long amount;           // 결제 금액
  private String customerEmail;  // 고객 이메일
  private String customerName;   // 고객 이름
}
