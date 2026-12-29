package net.ravik_cms.ravik_backend.payment.controller;

import net.ravik_cms.ravik_backend.payment.dtos.CreatePaymentDto;
import net.ravik_cms.ravik_backend.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentControllerTest {
    private static final String JSON = "{\"amount\":40.0,\"payee\":\"Supplier\"}";
    private static final MockMultipartFile PAYMENT =
            new MockMultipartFile("payment", "", MediaType.APPLICATION_JSON_VALUE, JSON.getBytes());
    private static final MockMultipartFile RECEIPT =
            new MockMultipartFile("receipts", "receipt.pdf", MediaType.APPLICATION_PDF_VALUE, new byte[]{1});

    private final PaymentService service = mock(PaymentService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new PaymentController(service)).build();
    private final UUID id = UUID.randomUUID();

    @Test
    void stillAcceptsPlainJson() throws Exception {
        mvc.perform(post("/api/v1/payments/{id}", id).contentType(MediaType.APPLICATION_JSON).content(JSON))
                .andExpect(status().isCreated());

        verify(service).addPayment(eq(id), argThat(PaymentControllerTest::isParsed), eq(List.of()));
    }

    @Test
    void acceptsMultipartWithoutReceipts() throws Exception {
        mvc.perform(multipart("/api/v1/payments/{id}", id).file(PAYMENT)).andExpect(status().isCreated());

        verify(service).addPayment(eq(id), argThat(PaymentControllerTest::isParsed), isNull());
    }

    @Test
    void acceptsMultipartWithSeveralReceipts() throws Exception {
        mvc.perform(multipart("/api/v1/payments/{id}", id).file(PAYMENT).file(RECEIPT).file(RECEIPT))
                .andExpect(status().isCreated());

        verify(service).addPayment(eq(id), argThat(PaymentControllerTest::isParsed), eq(List.of(RECEIPT, RECEIPT)));
    }

    @Test
    void addsReceiptsLater() throws Exception {
        mvc.perform(multipart("/api/v1/payments/{id}/receipts", id).file(RECEIPT)).andExpect(status().isCreated());

        verify(service).addReceipts(id, List.of(RECEIPT));
    }

    private static boolean isParsed(CreatePaymentDto dto) {
        return dto.getAmount() == 40.0 && "Supplier".equals(dto.getPayee());
    }
}
