package com.rabbyte.e_flow_learning.shared.exception;

import com.rabbyte.e_flow_learning.shared.response.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandleTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandle())
                .build();
    }

    @Test
    void testHandleGlobalException() throws Exception {
        mockMvc.perform(get("/test/exception"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("An unexpected error occurred")))
                .andExpect(jsonPath("$.data", nullValue()))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void testHandleValidationExceptions() throws Exception {
        String invalidBody = "{\"name\":\"\"}";
        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.data.name", is("Name cannot be blank")))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void testHandleResourceNotFoundException() throws Exception {
        mockMvc.perform(get("/test/notfound"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Resource not found message")))
                .andExpect(jsonPath("$.data", nullValue()))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void testHandleBusinessRuleViolationException() throws Exception {
        mockMvc.perform(get("/test/business-rule-violation"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", is("Business rule violation message")))
                .andExpect(jsonPath("$.data", nullValue()))
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @RestController
    static class TestController {

        @GetMapping("/test/exception")
        public void throwException() {
            throw new RuntimeException("Test runtime exception");
        }

        @GetMapping("/test/notfound")
        public void throwNotFound() throws ResourceNotFoundException {
            throw new ResourceNotFoundException("Resource not found message");
        }

        @GetMapping("/test/business-rule-violation")
        public void throwBusinessRuleViolation() {
            throw new BusinessRuleViolationException("Business rule violation message");
        }

        @PostMapping("/test/validation")
        public ApiResponse<String> testValidation(@Valid @RequestBody TestRequest request) {
            return ApiResponse.success("Valid");
        }
    }

    @Data
    static class TestRequest {
        @NotBlank(message = "Name cannot be blank")
        private String name;
    }
}
