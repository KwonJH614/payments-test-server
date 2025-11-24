package com.gbsw.payments.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// 결제 승인 응답 DTO
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PaymentResponseDto {
  private String paymentKey;
  private String orderId;
  private String orderName;
  private String status;         // READY, IN_PROGRESS, WAITING_FOR_DEPOSIT, DONE, CANCELED, PARTIAL_CANCELED, ABORTED, EXPIRED
  private Long totalAmount;
  private String method;         // 카드, 가상계좌, 계좌이체 등
  private String requestedAt;
  private String approvedAt;
  private Card card;
  private VirtualAccount virtualAccount;

  @Data
  @NoArgsConstructor
  @AllArgsConstructor
  public static class Card {
    private String company;
    private String number;
    private String installmentPlanMonths;
    private String approveNo;
    private String cardType;
    private String ownerType;
  }

  @Data
  @NoArgsConstructor
  @AllArgsConstructor
  public static class VirtualAccount {
    private String accountType;
    private String accountNumber;
    private String bankCode;
    private String customerName;
    private String dueDate;
    private String refundStatus;
  }
}