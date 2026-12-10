package control;

import model.bean.CustomerBean;
import model.bean.OrdersBean;
import model.dao.CustomerDAO;
import model.dao.OrdersDAO;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerControllerTest {
    @Test
    void profilePageLoadsOrdersForCurrentCustomer() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(8);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getRequestDispatcher("/views/secure/customerProfile.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<OrdersDAO> construction = mockConstruction(
                OrdersDAO.class,
                (dao, context) -> when(dao.doRetrieveAllByCustomerId(8))
                        .thenReturn(Collections.singletonList(new OrdersBean())))) {
            new CustomerController().doGet(request, response);
            verify(construction.constructed().get(0)).doRetrieveAllByCustomerId(8);
        }

        verify(request).setAttribute(eq("ordersList"), any());
        verify(dispatcher).forward(request, response);
    }

    @Test
    void profileUpdateMutatesCustomerAndPersistsChanges() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        CustomerBean customer = new CustomerBean();
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getParameter("customerId")).thenReturn("8");
        when(request.getParameter("username")).thenReturn("ada");
        when(request.getParameter("name")).thenReturn("Ada");
        when(request.getParameter("surname")).thenReturn("Lovelace");
        when(request.getParameter("email")).thenReturn("ada@example.test");
        when(request.getParameter("phone")).thenReturn("123");
        when(request.getRequestDispatcher("/views/secure/customerProfile.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<CustomerDAO> construction = mockConstruction(CustomerDAO.class)) {
            new CustomerController().doPost(request, response);
            verify(construction.constructed().get(0)).doUpdate(customer);
        }

        assertEquals(8, customer.getCustomerId());
        assertEquals("ada", customer.getUsername());
        assertEquals("Ada", customer.getName());
        verify(dispatcher).forward(request, response);
    }

    @Test
    void profileUpdateReportsDatabaseFailure() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getParameter("customerId")).thenReturn("8");
        when(request.getParameter("username")).thenReturn("ada");
        when(request.getParameter("name")).thenReturn("Ada");
        when(request.getParameter("surname")).thenReturn("Lovelace");
        when(request.getParameter("email")).thenReturn("ada@example.test");
        when(request.getParameter("phone")).thenReturn("123");

        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> org.mockito.Mockito.doThrow(new java.sql.SQLException("offline"))
                        .when(dao).doUpdate(any(CustomerBean.class)))) {
            new CustomerController().doPost(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(response).sendRedirect("/views/fallback.jsp");
    }
}
