package admin;

import control.admin.AdminCatalogController;
import control.admin.AdminManageProducts;
import model.dao.CustomerDAO;
import model.dao.OrdersDAO;
import model.dao.ProductDAO;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletConfig;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.sql.SQLException;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminControllerErrorTest {
    @Test
    void usersPageRendersNullWhenCustomerDaoFails() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher("/views/admin/secure/users.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> when(dao.doRetrieveAll()).thenThrow(new SQLException("offline")))) {
            new AdminVisualizeUsersController().doGet(request, response);
        }

        verify(request).setAttribute("customers", null);
        verify(dispatcher).forward(request, response);
    }

    @Test
    void ordersPageSetsBadRequestWhenDaoFails() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher("/views/admin/secure/orders.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<OrdersDAO> ignored = mockConstruction(
                OrdersDAO.class,
                (dao, context) -> when(dao.doRetrieveAll()).thenThrow(new SQLException("offline")))) {
            new AdminVisualizeOrdersController().doGet(request, response);
        }

        verify(request).setAttribute("orders", null);
        verify(response).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        verify(dispatcher).forward(request, response);
    }

    @Test
    void adminCatalogForwardsNullProductsWhenDaoFails() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        ServletContext context = mock(ServletContext.class);
        when(context.getRequestDispatcher("/views/admin/secure/catalog.jsp")).thenReturn(dispatcher);
        AdminCatalogHarness controller = new AdminCatalogHarness();
        ServletConfig config = mock(ServletConfig.class);
        when(config.getServletContext()).thenReturn(context);
        controller.init(config);

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, construction) -> when(dao.doRetriveAll()).thenThrow(new SQLException("offline")))) {
            controller.invoke(request, response);
        }

        verify(request).setAttribute("products", null);
        verify(dispatcher).forward(request, response);
    }

    @Test
    void deletingProductHandlesDaoFailure() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("op")).thenReturn("del");
        when(request.getParameter("id")).thenReturn("4");

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> org.mockito.Mockito.doThrow(new SQLException("offline"))
                        .when(dao).doDelete(4))) {
            new AdminManageProductsHarness().invoke(request, response);
        }

        verify(response).sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    private static class AdminCatalogHarness extends AdminCatalogController {
        private void invoke(HttpServletRequest request, HttpServletResponse response) throws Exception {
            doGet(request, response);
        }
    }

    private static class AdminManageProductsHarness extends AdminManageProducts {
        private void invoke(HttpServletRequest request, HttpServletResponse response) throws Exception {
            doGet(request, response);
        }
    }
}
