package com.gbsw.payments.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// 에러 응답 DTO
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TossPaymentError {
  private String code;
  private String message;
}