package control;

import model.bean.CustomerBean;
import model.bean.PaymentMethodBean;
import model.dao.CustomerDAO;
import model.dao.PaymentMethodDAO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationAndPaymentControllerTest {
    @Test
    void registrationCredentialCheckReturnsTrueOrFalseJson() throws Exception {
        for (boolean exists : new boolean[]{true, false}) {
            HttpServletRequest request = mock(HttpServletRequest.class);
            HttpServletResponse response = mock(HttpServletResponse.class);
            StringWriter body = new StringWriter();
            when(request.getParameter("checkCredential")).thenReturn("ada@example.test");
            when(response.getWriter()).thenReturn(new PrintWriter(body));

            try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                    CustomerDAO.class,
                    (dao, context) -> when(dao.doesCredentialExists("ada@example.test")).thenReturn(exists))) {
                new RegisterController().doGet(request, response);
            }

            verify(response).setStatus(HttpServletResponse.SC_OK);
            assertEquals(true, body.toString().contains("\"credential\":\"" + exists + "\""));
        }
    }

    @Test
    void registrationPersistsTrimmedDetailsAndStartsNonAdminSession() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getParameter("name")).thenReturn(" Ada ");
        when(request.getParameter("surname")).thenReturn(" Lovelace ");
        when(request.getParameter("username")).thenReturn(" ada ");
        when(request.getParameter("email")).thenReturn(" ada@example.test ");
        when(request.getParameter("phone")).thenReturn(" 123 ");
        when(request.getParameter("password")).thenReturn("secret");
        when(request.getSession()).thenReturn(session);
        when(request.getContextPath()).thenReturn("/shop");

        try (MockedConstruction<CustomerDAO> construction = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> {
                try {
                    org.mockito.Mockito.doAnswer(invocation -> {
                        CustomerBean saved = invocation.getArgument(0);
                        assertEquals("Ada", saved.getName());
                        assertEquals("ada@example.test", saved.getEmail());
                        assertEquals(64, saved.getPswHash().length());
                        return null;
                    }).when(dao).doSave(any(CustomerBean.class));
                } catch (SQLException e) {
                    throw new AssertionError(e);
                }
                })) {
            new RegisterController().doPost(request, response);
            verify(construction.constructed().get(0)).doSave(any(CustomerBean.class));
        }

        verify(session).removeAttribute("isAdmin");
        verify(session).setAttribute("isAdmin", false);
        verify(response).sendRedirect("/shop/login");
    }

    @Test
    void registrationCredentialLookupReportsDatabaseAndWriterFailures() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("checkCredential")).thenReturn("ada");
        when(response.getWriter()).thenReturn(new PrintWriter(new StringWriter()));
        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> when(dao.doesCredentialExists("ada"))
                        .thenThrow(new SQLException("offline")))) {
            new RegisterController().doGet(request, response);
        }
        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

        HttpServletRequest writeRequest = mock(HttpServletRequest.class);
        HttpServletResponse writeResponse = mock(HttpServletResponse.class);
        when(writeRequest.getParameter("checkCredential")).thenReturn("ada");
        when(writeResponse.getWriter()).thenThrow(new java.io.IOException("write failed"));
        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(CustomerDAO.class)) {
            new RegisterController().doGet(writeRequest, writeResponse);
        }
        verify(writeResponse).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(writeResponse).sendRedirect("views/fallback.jsp");
    }

    @Test
    void registrationDatabaseFailureShowsRegistrationError() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getParameter("name")).thenReturn("Ada");
        when(request.getParameter("surname")).thenReturn("Lovelace");
        when(request.getParameter("username")).thenReturn("ada");
        when(request.getParameter("email")).thenReturn("ada@example.test");
        when(request.getParameter("phone")).thenReturn("123");
        when(request.getParameter("password")).thenReturn("secret");
        when(request.getRequestDispatcher("/views/register.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> org.mockito.Mockito.doThrow(new SQLException("offline"))
                        .when(dao).doSave(any(CustomerBean.class)))) {
            new RegisterController().doPost(request, response);
        }

        verify(request).setAttribute("registrationError", "Ops...qualcosa è andato storto. Ritenta per favore.");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void paymentMethodControllerPersistsValidJsonWithSessionCustomerId() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(23);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getReader()).thenReturn(new java.io.BufferedReader(
                new StringReader("{\"customerId\":999,\"owner\":\"Ada\",\"cardNumber\":\"4111\",\"expireDate\":\"04/2028\"}")));
        when(response.getWriter()).thenReturn(new PrintWriter(new StringWriter()));

        try (MockedConstruction<PaymentMethodDAO> construction = mockConstruction(PaymentMethodDAO.class)) {
            new PaymentMethodController().doPost(request, response);
            ArgumentCaptor<PaymentMethodBean> captor = ArgumentCaptor.forClass(PaymentMethodBean.class);
            verify(construction.constructed().get(0)).doSave(captor.capture());
            assertEquals(23, captor.getValue().getCustomerId());
            assertEquals("Ada", captor.getValue().getOwner());
        }

        verify(response).setStatus(HttpServletResponse.SC_OK);
    }

    @Test
    void paymentMethodControllerReturnsBadRequestForInvalidJson() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(23);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getReader()).thenReturn(new java.io.BufferedReader(new StringReader("{")));
        when(response.getWriter()).thenReturn(new PrintWriter(new StringWriter()));

        try (MockedConstruction<PaymentMethodDAO> construction = mockConstruction(PaymentMethodDAO.class)) {
            new PaymentMethodController().doPost(request, response);
            verify(construction.constructed().get(0)).doSave(any(PaymentMethodBean.class));
        }

        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
    }

    @Test
    void paymentMethodControllerRedirectsWhenPersistenceFails() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(23);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getReader()).thenReturn(new java.io.BufferedReader(
                new StringReader("{\"owner\":\"Ada\",\"expireDate\":\"04/2028\"}")));
        when(response.getWriter()).thenReturn(new PrintWriter(new StringWriter()));

        try (MockedConstruction<PaymentMethodDAO> ignored = mockConstruction(
                PaymentMethodDAO.class,
                (dao, context) -> org.mockito.Mockito.doThrow(new SQLException("offline"))
                        .when(dao).doSave(any(PaymentMethodBean.class)))) {
            new PaymentMethodController().doPost(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(response).sendRedirect("views/fallback.jsp");
    }

    @Test
    void paymentMethodControllerHandlesReaderAndWriterFailures() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(23);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getReader()).thenThrow(new java.io.IOException("read failed"));
        when(response.getWriter()).thenReturn(new PrintWriter(new StringWriter()));

        try (MockedConstruction<PaymentMethodDAO> ignored = mockConstruction(PaymentMethodDAO.class)) {
            new PaymentMethodController().doPost(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    @Test
    void paymentMethodControllerRedirectsWhenJsonResponseCannotBeWritten() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(23);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getReader()).thenReturn(new java.io.BufferedReader(new StringReader("{}")));
        when(response.getWriter()).thenThrow(new java.io.IOException("write failed"));

        try (MockedConstruction<PaymentMethodDAO> daos = mockConstruction(PaymentMethodDAO.class)) {
            new PaymentMethodController().doPost(request, response);
            assertEquals(0, daos.constructed().size());
        }

        verify(response).sendRedirect("views/fallback.jsp");
        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }
}
