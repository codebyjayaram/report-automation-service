package com.jayaram.report_automation_service.serviceImpl;

import com.jayaram.report_automation_service.dto.ExpenseDto;
import com.jayaram.report_automation_service.service.DocumentService;
import com.jayaram.report_automation_service.service.ExpensePdfService;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

@Service
public class DocumentServiceImpl implements DocumentService  {

    private static final Logger log = LoggerFactory.getLogger(DocumentServiceImpl.class);

    private static final ParameterizedTypeReference<List<ExpenseDto>> EXPENSE_LIST_TYPE =
            new ParameterizedTypeReference<>() {
            };

    private final WebClient webClient;
    private final ExpensePdfService expensePdfService;

    @Value("${document.expense.details-url:http://localhost:8086/expenseservice/api/v1/expense-reports/details}")
    private String expenseDetailsUrl;

    @Value("${document.expense.api-timeout-seconds:10}")
    private long expenseApiTimeoutSeconds;

    public DocumentServiceImpl(WebClient.Builder webClientBuilder, ExpensePdfService expensePdfService) {
        this.webClient = webClientBuilder.build();
        this.expensePdfService = expensePdfService;
    }

    @Override
    public byte[] generateExpenseReportPdf(
            Long userId,
            LocalDate startDate,
            LocalDate endDate,
            String authorizationHeader
    ) {
        log.info("Generating expense report PDF: userId={}, startDate={}, endDate={}", userId, startDate, endDate);
        List<ExpenseDto> expenses = fetchExpenses(userId, startDate, endDate, authorizationHeader);
        return expensePdfService.generateExpenseReport(expenses, userId, startDate, endDate);
    }

    private List<ExpenseDto> fetchExpenses(
            Long userId,
            LocalDate startDate,
            LocalDate endDate,
            String authorizationHeader
    ) {
        try {
            log.debug("Fetching expenses: userId={}, startDate={}, endDate={}, url={}", userId, startDate, endDate,
                    expenseDetailsUrl);
            return webClient
                    .get()
                    .uri(UriComponentsBuilder.fromUriString(expenseDetailsUrl)
                            .queryParam("userId", userId)
                            .queryParam("startDate", startDate)
                            .queryParam("endDate", endDate)
                            .build(true)
                            .toUri())
                    .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .onStatus(
                            HttpStatusCode::is4xxClientError,
                            response -> response.bodyToMono(String.class)
                                    .defaultIfEmpty("")
                                    .flatMap(body -> Mono.error(new ResponseStatusException(
                                            response.statusCode(),
                                            "Expense API client error: " + sanitize(body))))
                    )
                    .onStatus(
                            HttpStatusCode::is5xxServerError,
                            response -> response.bodyToMono(String.class)
                                    .defaultIfEmpty("")
                                    .flatMap(body -> Mono.error(new ResponseStatusException(
                                            HttpStatus.BAD_GATEWAY,
                                            "Expense API server error: " + sanitize(body))))
                    )
                    .bodyToMono(EXPENSE_LIST_TYPE)
                    .timeout(Duration.ofSeconds(expenseApiTimeoutSeconds))
                    .blockOptional()
                    .orElse(List.of());
        } catch (ResponseStatusException ex) {
            log.warn("Expense API returned status: status={}, message={}", ex.getStatusCode().value(), ex.getReason());
            throw ex;
        } catch (WebClientRequestException ex) {
            if (isTimeout(ex)) {
                log.warn("Expense API request timed out");
                throw new ResponseStatusException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "Expense API request timed out",
                        ex
                );
            }
            log.warn("Failed to connect to Expense API", ex);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Failed to connect to Expense API",
                    ex
            );
        } catch (RuntimeException ex) {
            if (isTimeout(ex)) {
                log.warn("Expense API request timed out", ex);
                throw new ResponseStatusException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "Expense API request timed out",
                        ex
                );
            }
            log.error("Unexpected error while generating expense report", ex);
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unexpected error while generating expense report",
                    ex
            );
        }
    }

    private boolean isTimeout(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof TimeoutException || current.getClass().getSimpleName().contains("Timeout")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private String sanitize(String body) {
        if (body == null || body.isBlank()) {
            return "No error payload";
        }
        String cleaned = body.replaceAll("[\\r\\n]+", " ").trim();
        return cleaned.length() > 300 ? cleaned.substring(0, 300) + "..." : cleaned;
    }

}
