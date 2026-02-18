package com.example.qualifier;

import org.springframework.boot.CommandLineRunner;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Component
public class StartupRunner implements CommandLineRunner {

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public void run(String... args) {

        // ====== PUT YOUR REAL DETAILS ======
        String name = "John Doe";
        String regNo = "REG12347";
        String email = "john@example.com";
        // ===================================

        try {

            // STEP 1: Generate Webhook
            String generateUrl =
                    "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("name", name);
            requestBody.put("regNo", regNo);
            requestBody.put("email", email);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, String>> requestEntity =
                    new HttpEntity<>(requestBody, headers);

            ResponseEntity<Map> response =
                    restTemplate.postForEntity(generateUrl, requestEntity, Map.class);

            Map body = response.getBody();

            String webhookUrl = (String) body.get("webhook");
            String accessToken = (String) body.get("accessToken");

            System.out.println("Webhook Generated Successfully");

            // STEP 2: Decide Question
            int lastTwoDigits = Integer.parseInt(regNo.substring(regNo.length() - 2));
            String finalQuery;

            if (lastTwoDigits % 2 == 0) {
                finalQuery = getQuestion2Query();
                System.out.println("Solving Question 2");
            } else {
                finalQuery = getQuestion1Query();
                System.out.println("Solving Question 1");
            }

            // STEP 3: Submit Solution
            Map<String, String> submission = new HashMap<>();
            submission.put("finalQuery", finalQuery);

            HttpHeaders submitHeaders = new HttpHeaders();
            submitHeaders.setContentType(MediaType.APPLICATION_JSON);
            submitHeaders.set("Authorization", accessToken);
            System.out.println("token"+ accessToken);
            HttpEntity<Map<String, String>> submitEntity =
                    new HttpEntity<>(submission, submitHeaders);

            restTemplate.postForEntity(webhookUrl, submitEntity, String.class);

            System.out.println("Submission Completed Successfully");

        } catch (Exception e) {
            System.out.println("Something went wrong:");
            e.printStackTrace();
        }
    }

    // ================= QUESTION 1 =================
    private String getQuestion1Query() {
        return """
        SELECT d.department_name,
               SUM(p.amount) AS salary,
               CONCAT(e.first_name, ' ', e.last_name) AS employee_name,
               TIMESTAMPDIFF(YEAR, e.dob, CURDATE()) AS age
        FROM employee e
        JOIN department d ON e.department = d.department_id
        JOIN payments p ON e.emp_id = p.emp_id
        WHERE DAY(p.payment_time) <> 1
        GROUP BY d.department_id, e.emp_id
        ORDER BY d.department_id DESC;
        """;
    }

    // ================= QUESTION 2 =================
    private String getQuestion2Query() {
        return """
        SELECT d.department_name,
               AVG(TIMESTAMPDIFF(YEAR, e.dob, CURDATE())) AS average_age,
               GROUP_CONCAT(CONCAT(e.first_name, ' ', e.last_name) SEPARATOR ', ') AS employee_list
        FROM employee e
        JOIN department d ON e.department = d.department_id
        JOIN payments p ON e.emp_id = p.emp_id
        WHERE p.amount > 70000
        GROUP BY d.department_id
        ORDER BY d.department_id DESC;
        """;
    }
}
