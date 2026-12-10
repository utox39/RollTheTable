package admin;

import model.dao.CustomerDAO;
import model.dao.OrdersDAO;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.sql.Date;
import java.util.Collections;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminOrderViewsTest {
    @Test
    void usersPageDisplaysRetrievedCustomers() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher("/views/admin/secure/users.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> when(dao.doRetrieveAll()).thenReturn(Collections.emptyList()))) {
            new AdminVisualizeUsersController().doGet(request, response);
        }

        verify(request).setAttribute("customers", Collections.emptyList());
        verify(dispatcher).forward(request, response);
    }

    @Test
    void ordersPageRetrievesAllOrdersWithoutFilters() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher("/views/admin/secure/orders.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<OrdersDAO> construction = mockConstruction(
                OrdersDAO.class,
                (dao, context) -> when(dao.doRetrieveAll()).thenReturn(Collections.emptyList()))) {
            new AdminVisualizeOrdersController().doGet(request, response);
            verify(construction.constructed().get(0)).doRetrieveAll();
        }

        verify(response).setContentType("text/html");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void ordersPageCanFilterByCustomer() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getParameter("customerId")).thenReturn("42");
        when(request.getRequestDispatcher("/views/admin/secure/orders.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<OrdersDAO> construction = mockConstruction(
                OrdersDAO.class,
                (dao, context) -> when(dao.doRetrieveAllByCustomerId(42)).thenReturn(Collections.emptyList()))) {
            new AdminVisualizeOrdersController().doGet(request, response);
            verify(construction.constructed().get(0)).doRetrieveAllByCustomerId(42);
        }

        verify(dispatcher).forward(request, response);
    }

    @Test
    void ordersPageCanFilterByDateRange() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        Date start = Date.valueOf("2026-01-01");
        Date end = Date.valueOf("2026-12-31");
        when(request.getParameter("startDate")).thenReturn(start.toString());
        when(request.getParameter("endDate")).thenReturn(end.toString());
        when(request.getRequestDispatcher("/views/admin/secure/orders.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<OrdersDAO> construction = mockConstruction(
                OrdersDAO.class,
                (dao, context) -> when(dao.doRetrieveOrdersByDateRange(start, end))
                        .thenReturn(Collections.emptyList()))) {
            new AdminVisualizeOrdersController().doGet(request, response);
            verify(construction.constructed().get(0)).doRetrieveOrdersByDateRange(start, end);
        }

        verify(dispatcher).forward(request, response);
    }
}
