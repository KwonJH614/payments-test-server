package com.gbsw.payments.service;

import com.gbsw.payments.dto.PaymentConfirmDto;
import com.gbsw.payments.dto.PaymentResponseDto;
import com.gbsw.payments.dto.TossPaymentError;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class TossPaymentService {

  @Value("${toss.payments.secret-key}")
  private String secretKey;

  @Value("${toss.payments.api-url}")
  private String apiUrl;

  private final WebClient webClient;

  public Mono<PaymentResponseDto> confirmPayment(PaymentConfirmDto dto) {

    String basicAuth = "Basic " + Base64.getEncoder()
        .encodeToString((secretKey + ":").getBytes());

    return webClient.post()
        .uri("https://api.tosspayments.com/v1/payments/confirm")
        .header("Authorization", basicAuth)
        .header("Content-Type", "application/json")
        .bodyValue(dto)
        .retrieve()
        .onStatus(
            HttpStatusCode::is4xxClientError,
            response -> response.bodyToMono(String.class)
                .flatMap(body -> {
                  log.error("토스 4xx 에러: {}", body);
                  return Mono.error(new RuntimeException("토스 요청 오류(4xx): " + body));
                })
        )
        .onStatus(
            HttpStatusCode::is5xxServerError,
            response -> response.bodyToMono(String.class)
                .flatMap(body -> {
                  log.error("토스 5xx 에러: {}", body);
                  return Mono.error(new RuntimeException("토스 서버 오류(5xx): " + body));
                })
        )
        .bodyToMono(PaymentResponseDto.class)
        .doOnNext(r -> log.info("토스 결제 승인 응답: {}", r))
        .switchIfEmpty(Mono.error(new RuntimeException("토스 응답이 비어 있습니다 (null body)")));
  }


  public Mono<PaymentResponseDto> getPayment(String paymentKey) {
    log.info("결제 조회 - paymentKey: {}", paymentKey);

    return webClient.get()
        .uri(apiUrl + "/payments/{paymentKey}", paymentKey)
        .header(HttpHeaders.AUTHORIZATION, createAuthHeader())
        .retrieve()
        .onStatus(
            status -> status.is4xxClientError() || status.is5xxServerError(),
            response -> response.bodyToMono(TossPaymentError.class)
                .flatMap(error -> Mono.error(new RuntimeException(
                    "결제 조회 실패: " + error.getMessage()
                )))
        )
        .bodyToMono(PaymentResponseDto.class);
  }

  private String createAuthHeader() {
    String credentials = secretKey + ":";
    String encodedCredentials = Base64.getEncoder()
        .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    return "Basic " + encodedCredentials;
  }
}
