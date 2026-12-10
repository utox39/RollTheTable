package control;

import model.bean.AddressBean;
import model.bean.CustomerBean;
import model.dao.AddressDAO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;

import javax.servlet.ReadListener;
import javax.servlet.ServletInputStream;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.ByteArrayInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AddressControllerTest {
    @Test
    void addressSaveUsesCustomerFromSessionInsteadOfRequestBody() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(55);
        StringWriter responseBody = new StringWriter();
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getInputStream()).thenReturn(inputStream(
                "{\"customerId\":999,\"name\":\"Ada\",\"city\":\"Roma\"}"
        ));
        when(response.getWriter()).thenReturn(new PrintWriter(responseBody));

        try (MockedConstruction<AddressDAO> construction = mockConstruction(AddressDAO.class)) {
            new AddressController().doPost(request, response);

            ArgumentCaptor<AddressBean> addressCaptor = ArgumentCaptor.forClass(AddressBean.class);
            verify(construction.constructed().get(0)).doSave(addressCaptor.capture());
            assertEquals(55, addressCaptor.getValue().getCustomerId());
            assertEquals("Ada", addressCaptor.getValue().getName());
            verify(response).setStatus(HttpServletResponse.SC_OK);
        }
    }

    @Test
    void addressSaveReturnsBadRequestForMalformedJson() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(12);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getInputStream()).thenReturn(inputStream("{"));
        when(response.getWriter()).thenReturn(new PrintWriter(new StringWriter()));

        try (MockedConstruction<AddressDAO> ignored = mockConstruction(AddressDAO.class)) {
            new AddressController().doPost(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
    }

    @Test
    void addressSaveSetsServerErrorWhenPersistenceFails() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(12);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getInputStream()).thenReturn(inputStream("{\"name\":\"Ada\"}"));
        when(response.getWriter()).thenReturn(new PrintWriter(new StringWriter()));

        try (MockedConstruction<AddressDAO> ignored = mockConstruction(
                AddressDAO.class,
                (dao, context) -> org.mockito.Mockito.doThrow(new java.sql.SQLException("offline"))
                        .when(dao).doSave(org.mockito.ArgumentMatchers.any(AddressBean.class)))) {
            new AddressController().doPost(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    @Test
    void addressSaveReportsResponseWriterFailure() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getInputStream()).thenReturn(inputStream("{\"name\":\"Ada\"}"));
        when(response.getWriter()).thenThrow(new java.io.IOException("write failed"));

        try (MockedConstruction<AddressDAO> ignored = mockConstruction(AddressDAO.class)) {
            new AddressController().doPost(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    private ServletInputStream inputStream(String json) {
        ByteArrayInputStream input = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
        return new ServletInputStream() {
            @Override
            public boolean isFinished() {
                return input.available() == 0;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setReadListener(ReadListener readListener) {
                throw new UnsupportedOperationException();
            }

            @Override
            public int read() {
                return input.read();
            }
        };
    }
}
