package com.example.Bajaj.demo.runner;

import com.example.Bajaj.demo.model.GenerateWebhookResponse;
import com.example.Bajaj.demo.entity.SolutionRecord;
import com.example.Bajaj.demo.repository.SolutionRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.Map;
import java.time.Instant;

    @Component
    public class StartupRunner implements ApplicationRunner {

        private final WebClient webClient;
        private final SolutionRepository repo;

        public StartupRunner(WebClient webClient, SolutionRepository repo) {
            this.webClient = webClient;
            this.repo = repo;
        }

        @Value("${app.name}") private String name;
        @Value("${app.regNo}") private String regNo;
        @Value("${app.email}") private String email;
        @Value("${app.generateWebhookUrl}") private String genUrl;
        @Value("${app.testWebhookUrl}") private String testUrl;

        @Override
        public void run(ApplicationArguments args) throws Exception {
            System.out.println(" Application started... Registering with webhook API...");

            // Step 1: Send registration request
            Map<String, String> body = Map.of("name", name, "regNo", regNo, "email", email);
            GenerateWebhookResponse resp = webClient.post()
                    .uri(genUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(GenerateWebhookResponse.class)
                    .block();

            if (resp == null) {
                System.out.println(" Registration failed. Check network or API URL.");
                return;
            }

            String webhook = resp.getWebhook();
            String token = resp.getAccessToken();

            System.out.println(" Registered successfully!");
            System.out.println("Webhook: " + webhook);
            System.out.println("Access Token: " + token);


            String finalQuery = "SELECT p.AMOUNT AS SALARY, CONCAT(e.FIRSTNAME, ' ', e.LASTNAME) AS NAME, TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE, d.DEPARTMENTNAME FROM PAYMENTS p JOIN EMPLOYEE e ON p.EMPID = e.EMPID JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENTID WHERE DAY(p.PAYMENTTIME) != 1 ORDER BY p.AMOUNT DESC LIMIT 1;";


            // Step 3: Save to DB
            SolutionRecord record = new SolutionRecord();
            record.setRegNo(regNo);
            record.setWebhookUrl(webhook);
            record.setFinalQuery(finalQuery);
            record.setCreatedAt(Instant.now());
            record.setStatus("PENDING");
            repo.save(record);

            // Step 4: Send final query to testWebhook
            Map<String, String> submitBody = Map.of("finalQuery", finalQuery);
            try {
                webClient.post()
                    .uri("https://bfhldevapigw.healthrx.co.in/hiring/testWebhook/JAVA")
                    .header("Authorization","Bearer"+"eyJhbGciOiJIUzI1NiJ9.eyJyZWdObyI6IjExMjIxNTAyNSIsIm5hbWUiOiJBbnNodWwgUmFuYSIsImVtYWlsIjoiMTEyMjE1MDI1QGNzZS5paWl0cC5hYy5pbiIsInN1YiI6IndlYmhvb2stdXNlciIsImlhdCI6MTc1OTc1MTQ3OSwiZXhwIjoxNzU5NzUyMzc5fQ.c_QYWS0-F2Tt4NXu-fFnCV0Cs-eqtOckiS8oeetE1MU")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(submitBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            } catch (WebClientResponseException e) {
                System.err.println("Failed to submit query: " + e.getRawStatusCode() + " " + e.getResponseBodyAsString());
            }

            record.setStatus("SENT");
            repo.save(record);

            System.out.println(" Final query submitted successfully!");
        }

    }

