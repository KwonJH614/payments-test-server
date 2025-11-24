package com.gbsw.payments.controller;

import com.gbsw.payments.dto.PaymentConfirmDto;
import com.gbsw.payments.dto.PaymentRequestDto;
import com.gbsw.payments.dto.PaymentResponseDto;
import com.gbsw.payments.service.TossPaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriUtils;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Controller
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentController {

  private final TossPaymentService paymentService;

  @Value("${toss.payments.client-key}")
  private String clientKey;

  @Value("${toss.payments.success-url}")
  private String successUrl;

  @Value("${toss.payments.fail-url}")
  private String failUrl;

  @GetMapping("/")
  public Mono<Void> root(ServerHttpResponse response) {
    response.setStatusCode(HttpStatus.FOUND);
    response.getHeaders().setLocation(URI.create("/payment.html"));
    return response.setComplete();
  }

  @GetMapping("/config")
  public Mono<ResponseEntity<Map<String, String>>> getPaymentConfig() {
    return Mono.just(ResponseEntity.ok(Map.of(
        "clientKey", clientKey,
        "successUrl", successUrl,
        "failUrl", failUrl
    )));
  }

  @PostMapping("/ready")
  public Mono<ResponseEntity<Map<String, Object>>> readyPayment(
      @RequestBody PaymentRequestDto requestDto) {

    log.info("결제 준비 - orderName: {}, amount: {}",
        requestDto.getOrderName(), requestDto.getAmount());

    String orderId = UUID.randomUUID().toString();
    LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(10);

    return Mono.just(ResponseEntity.ok(Map.of(
        "orderId", orderId,
        "amount", requestDto.getAmount(),
        "orderName", requestDto.getOrderName(),
        "customerEmail", requestDto.getCustomerEmail(),
        "customerName", requestDto.getCustomerName(),
        "expiresAt", expiresAt.toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
    )));
  }

  @PostMapping("/confirm")
  public Mono<ResponseEntity<PaymentResponseDto>> confirmPayment(
      @RequestBody PaymentConfirmDto confirmDto) {

    log.info("결제 승인 요청 - orderId: {}", confirmDto.getOrderId());

    return paymentService.confirmPayment(confirmDto)
        .map(response -> {
          if (response == null) {
            throw new RuntimeException("토스 응답이 비어 있습니다.");
          }
          if (!"DONE".equals(response.getStatus())) {
            throw new RuntimeException("결제 승인 실패: " + response.getStatus());
          }
          return ResponseEntity.ok(response);
        })
        .onErrorResume(error -> {
          log.error("결제 승인 오류: {}", error.getMessage());
          return Mono.error(error);
        });
  }

  /**
   * 성공 Redirect
   */
  @GetMapping("/success")
  public Mono<Void> paymentSuccess(
      @RequestParam String paymentKey,
      @RequestParam String orderId,
      @RequestParam Long amount,
      ServerHttpResponse response) {

    log.info("결제 성공 콜백 - orderId: {}, paymentKey: {}", orderId, paymentKey);

    PaymentConfirmDto confirmDto = PaymentConfirmDto.builder()
        .paymentKey(paymentKey)
        .orderId(orderId)
        .amount(amount)
        .build();

    return paymentService.confirmPayment(confirmDto)
        .flatMap(res -> {
          String redirectUrl = String.format(
              "/payment-success.html?orderId=%s&paymentKey=%s&amount=%s",
              orderId, paymentKey, amount
          );

          response.setStatusCode(HttpStatus.FOUND);
          response.getHeaders().setLocation(URI.create(redirectUrl));
          return response.setComplete();
        })
        .onErrorResume(error -> {
          log.error("결제 성공 처리 중 오류: {}", error.getMessage());
          response.setStatusCode(HttpStatus.FOUND);

          String encodedMsg = UriUtils.encode(error.getMessage(), StandardCharsets.UTF_8);
          String redirectUrl = "/payment-fail.html?code=ERROR&message=" + encodedMsg;

          response.getHeaders().setLocation(URI.create(redirectUrl));
          return response.setComplete();
        });
  }

  /**
   * 실패 Redirect
   */
  @GetMapping("/fail")
  public Mono<Void> paymentFail(
      @RequestParam String code,
      @RequestParam String message,
      @RequestParam(required = false) String orderId,
      ServerHttpResponse response) {

    log.error("결제 실패 - orderId: {}, code: {}, message: {}", orderId, code, message);

    String encodedMsg = UriUtils.encode(message, StandardCharsets.UTF_8);

    String redirectUrl = String.format(
        "/payment-fail.html?code=%s&message=%s&orderId=%s",
        code, encodedMsg,
        (orderId != null ? orderId : "")
    );

    response.setStatusCode(HttpStatus.FOUND);
    response.getHeaders().add(HttpHeaders.LOCATION, redirectUrl);

    return response.setComplete();
  }
}
