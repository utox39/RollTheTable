package control;

import model.bean.CustomerBean;
import model.dao.AddressDAO;
import model.dao.CartDAO;
import model.dao.CustomerDAO;
import model.dao.OrdersDAO;
import model.dao.ProductDAO;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.sql.SQLException;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ControllerErrorHandlingTest {
    @Test
    void catalogAndProductControllersHandleDaoFailures() throws Exception {
        HttpServletRequest catalogRequest = mock(HttpServletRequest.class);
        HttpServletResponse catalogResponse = mock(HttpServletResponse.class);
        RequestDispatcher catalogDispatcher = mock(RequestDispatcher.class);
        javax.servlet.ServletContext catalogContext = mock(javax.servlet.ServletContext.class);
        when(catalogContext.getRequestDispatcher("/views/catalog.jsp")).thenReturn(catalogDispatcher);
        CatalogController catalogController = new CatalogController();
        initialize(catalogController, catalogContext);
        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.doRetriveAll()).thenThrow(new SQLException("offline")))) {
            catalogController.doGet(catalogRequest, catalogResponse);
        }
        verify(catalogRequest).setAttribute("products", null);
        verify(catalogDispatcher).forward(catalogRequest, catalogResponse);

        HttpServletRequest productRequest = mock(HttpServletRequest.class);
        HttpServletResponse productResponse = mock(HttpServletResponse.class);
        RequestDispatcher productDispatcher = mock(RequestDispatcher.class);
        when(productRequest.getParameter("productId")).thenReturn("4");
        when(productRequest.getRequestDispatcher("/views/product.jsp")).thenReturn(productDispatcher);
        javax.servlet.ServletContext context = mock(javax.servlet.ServletContext.class);
        when(context.getRequestDispatcher("/views/product.jsp")).thenReturn(productDispatcher);
        ProductController productController = new ProductController();
        initialize(productController, context);
        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, construction) -> when(dao.doRetrieveById("4")).thenThrow(new SQLException("offline")))) {
            productController.doGet(productRequest, productResponse);
        }
        verify(productResponse).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(productDispatcher).forward(productRequest, productResponse);
    }

    @Test
    void homepageRedirectsWhenProductRetrievalFails() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.retrieveLatestProducts()).thenThrow(new SQLException("offline")))) {
            new HomepageController().doGet(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(response).sendRedirect("views/fallback.jsp");
        verify(request).setAttribute("latestProducts", null);
    }

    @Test
    void loginShowsErrorWhenAuthenticationFailsAtDatabase() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getParameter("login")).thenReturn("ada");
        when(request.getParameter("password")).thenReturn("secret");
        when(request.getRequestDispatcher("/views/login.jsp")).thenReturn(dispatcher);
        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> when(dao.authenticate(
                        org.mockito.ArgumentMatchers.eq("ada"), anyString()
                )).thenThrow(new SQLException("offline")))) {
            new LoginController().doPost(request, response);
        }

        verify(request).setAttribute("loginError", "Username o Password incorrette.");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void checkoutHandlesDaoFailureForAuthenticatedUser() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        try (MockedConstruction<CartDAO> ignored = mockConstruction(
                CartDAO.class,
                (dao, context) -> when(dao.retrieveCart(customer)).thenThrow(new SQLException("offline")))) {
            new CheckoutController().doGet(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(response).sendRedirect("/views/fallback.jsp");
    }

    @Test
    void cartDoesNotPersistWhenCustomerLookupFails() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("op")).thenReturn("get");
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        try (MockedConstruction<CustomerDAO> ignored = mockConstruction(
                CustomerDAO.class,
                (dao, context) -> when(dao.doRetriveById(0)).thenThrow(new SQLException("offline")))) {
            new CartController().doGet(request, response);
        }

        verify(response, never()).sendRedirect(anyString());
        verify(request, never()).getRequestDispatcher(anyString());
    }

    @Test
    void searchAndCustomerOrderViewHandleDatabaseFailures() throws Exception {
        HttpServletRequest searchRequest = mock(HttpServletRequest.class);
        HttpServletResponse searchResponse = mock(HttpServletResponse.class);
        when(searchRequest.getParameter("query")).thenReturn("book");
        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.searchProduct("book")).thenThrow(new SQLException("offline")))) {
            new SearchController().doGet(searchRequest, searchResponse);
        }
        verify(searchResponse).setStatus(HttpServletResponse.SC_BAD_REQUEST);
        verify(searchResponse).sendRedirect("views/fallback.jsp");

        HttpServletRequest customerRequest = mock(HttpServletRequest.class);
        HttpServletResponse customerResponse = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(4);
        when(customerRequest.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(customerRequest.getRequestDispatcher("/views/secure/customerProfile.jsp")).thenReturn(dispatcher);
        try (MockedConstruction<OrdersDAO> ignored = mockConstruction(
                OrdersDAO.class,
                (dao, context) -> when(dao.doRetrieveAllByCustomerId(4))
                        .thenThrow(new SQLException("offline")))) {
            new CustomerController().doGet(customerRequest, customerResponse);
        }
        verify(customerResponse).sendRedirect("/views/login.jsp");
        verify(dispatcher).forward(customerRequest, customerResponse);
    }

    @Test
    void orderSummaryRedirectsWhenPersistenceFails() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(4);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(session.getAttribute("cart")).thenReturn(new model.bean.CartBean());
        when(request.getParameter("paymentMethod")).thenReturn("1");
        when(request.getParameter("shippingAddress")).thenReturn("2");
        when(request.getParameter("billingAddress")).thenReturn("3");
        when(request.getParameter("shipping-option")).thenReturn("0");

        try (MockedConstruction<model.dao.PaymentMethodDAO> ignored = mockConstruction(
                model.dao.PaymentMethodDAO.class,
                (dao, context) -> when(dao.doRetriveById(1)).thenThrow(new SQLException("offline")))) {
            new OrderController().doGet(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        verify(response).sendRedirect("views/fallback.jsp");
    }

    @Test
    void addressControllerReturnsServerErrorWhenRequestStreamFails() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(4);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getInputStream()).thenThrow(new IOException("read failed"));
        when(response.getWriter()).thenReturn(new PrintWriter(new StringWriter()));
        try (MockedConstruction<AddressDAO> ignored = mockConstruction(AddressDAO.class)) {
            new AddressController().doPost(request, response);
        }

        verify(response).setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    private void initialize(javax.servlet.http.HttpServlet servlet, javax.servlet.ServletContext context)
            throws javax.servlet.ServletException {
        javax.servlet.ServletConfig config = mock(javax.servlet.ServletConfig.class);
        when(config.getServletContext()).thenReturn(context);
        servlet.init(config);
    }
}
