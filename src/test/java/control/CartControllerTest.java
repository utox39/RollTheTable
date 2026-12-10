package control;

import model.bean.CartBean;
import model.bean.CustomerBean;
import model.bean.ProductBean;
import model.dao.CartDAO;
import model.dao.CustomerDAO;
import model.dao.ProductDAO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CartControllerTest {
    @Test
    void addOperationCreatesSessionCartAndAddsProduct() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        ProductBean product = product("book-1");
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("op")).thenReturn("add");
        when(request.getParameter("productId")).thenReturn("book-1");
        when(session.getAttribute("loggedUser")).thenReturn(null);
        when(session.getAttribute("cart")).thenReturn(null);

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.doRetrieveById("book-1")).thenReturn(product))) {
            new CartController().doGet(request, response);
        }

        ArgumentCaptor<CartBean> cartCaptor = ArgumentCaptor.forClass(CartBean.class);
        verify(session).setAttribute(eq("cart"), cartCaptor.capture());
        assertNotNull(cartCaptor.getValue().getCart().get(product));
        assertEquals(1, cartCaptor.getValue().getCart().get(product));
        verify(response, org.mockito.Mockito.never()).sendRedirect(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void removeOperationRemovesMatchingProductFromExistingCart() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        ProductBean product = product("book-1");
        CartBean cart = new CartBean();
        cart.add(product);
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("op")).thenReturn("remove");
        when(request.getParameter("productId")).thenReturn("book-1");
        when(session.getAttribute("loggedUser")).thenReturn(null);
        when(session.getAttribute("cart")).thenReturn(cart);

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.doRetrieveById("book-1")).thenReturn(product))) {
            new CartController().doGet(request, response);
        }

        assertEquals(0, cart.getCart().size());
    }

    @Test
    void getOperationForwardsCartPageForGuest() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("op")).thenReturn("get");
        when(session.getAttribute("loggedUser")).thenReturn(null);
        when(request.getRequestDispatcher("/views/cart.jsp")).thenReturn(dispatcher);

        new CartController().doGet(request, response);

        verify(dispatcher).forward(request, response);
    }

    @Test
    void decreaseOperationReducesQuantityAndUnknownOperationRedirects() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        ProductBean product = product("book-1");
        CartBean cart = new CartBean();
        cart.add(product, 2);
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("op")).thenReturn("decrease", "unknown");
        when(request.getParameter("productId")).thenReturn("book-1");
        when(session.getAttribute("loggedUser")).thenReturn(null);
        when(session.getAttribute("cart")).thenReturn(cart);

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.doRetrieveById("book-1")).thenReturn(product))) {
            CartController controller = new CartController();
            controller.doGet(request, response);
            assertEquals(1, cart.getCart().get(product));
            controller.doGet(request, response);
        }

        verify(response).sendRedirect("views/fallback.jsp");
    }

    @Test
    void adminIsNotAllowedToUseCartOperations() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("isAdmin")).thenReturn(true);

        new CartController().doGet(request, response);

        verify(request, org.mockito.Mockito.never()).getParameter("op");
        verify(response, org.mockito.Mockito.never()).sendRedirect(
                org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void loggedInAddPersistsCartForCustomer() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = customer(7);
        ProductBean product = product("book-1");
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("op")).thenReturn("add");
        when(request.getParameter("productId")).thenReturn("book-1");
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(session.getAttribute("cart")).thenReturn(null);

        try (MockedConstruction<CustomerDAO> customers = mockConstruction(
                     CustomerDAO.class,
                     (dao, context) -> when(dao.doRetriveById(7)).thenReturn(customer));
             MockedConstruction<ProductDAO> products = mockConstruction(
                     ProductDAO.class,
                     (dao, context) -> when(dao.doRetrieveById("book-1")).thenReturn(product));
             MockedConstruction<CartDAO> carts = mockConstruction(CartDAO.class)) {
            new CartController().doGet(request, response);

            ArgumentCaptor<CartBean> cartCaptor = ArgumentCaptor.forClass(CartBean.class);
            verify(carts.constructed().get(0)).addToCart(org.mockito.ArgumentMatchers.eq(customer),
                    cartCaptor.capture());
            assertEquals(1, cartCaptor.getValue().getCart().get(product));
        }
    }

    @Test
    void loggedInGetLoadsPersistentCartBeforeForwarding() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        CustomerBean customer = customer(7);
        CartBean cart = new CartBean();
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("op")).thenReturn("get");
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(request.getRequestDispatcher("/views/cart.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<CustomerDAO> customers = mockConstruction(
                     CustomerDAO.class,
                     (dao, context) -> when(dao.doRetriveById(7)).thenReturn(customer));
             MockedConstruction<CartDAO> carts = mockConstruction(
                     CartDAO.class,
                     (dao, context) -> when(dao.retrieveCart(customer)).thenReturn(cart))) {
            new CartController().doGet(request, response);
        }

        verify(session).setAttribute("cart", cart);
        verify(dispatcher).forward(request, response);
    }

    @Test
    void loggedInDecreaseRemovesPersistentLineWhenQuantityReachesZero() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = customer(7);
        ProductBean product = product("book-1");
        CartBean cart = new CartBean();
        cart.add(product);
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("op")).thenReturn("decrease");
        when(request.getParameter("productId")).thenReturn("book-1");
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(session.getAttribute("cart")).thenReturn(cart);

        try (MockedConstruction<CustomerDAO> customers = mockConstruction(
                     CustomerDAO.class,
                     (dao, context) -> when(dao.doRetriveById(7)).thenReturn(customer));
             MockedConstruction<ProductDAO> products = mockConstruction(
                     ProductDAO.class,
                     (dao, context) -> when(dao.doRetrieveById("book-1")).thenReturn(product));
             MockedConstruction<CartDAO> carts = mockConstruction(CartDAO.class)) {
            new CartController().doGet(request, response);

            verify(carts.constructed().get(0)).removeFromCart(cart, product);
            verify(carts.constructed().get(0), org.mockito.Mockito.never())
                    .doUpdateQuantity(org.mockito.ArgumentMatchers.any(),
                            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyInt());
        }

        assertTrue(cart.getCart().isEmpty());
        verify(session).setAttribute("cart", cart);
    }

    @Test
    void loggedInDecreaseUpdatesPersistentLineWhenQuantityRemainsPositive() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = customer(7);
        ProductBean product = product("book-1");
        CartBean cart = new CartBean();
        cart.add(product, 2);
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("op")).thenReturn("decrease");
        when(request.getParameter("productId")).thenReturn("book-1");
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(session.getAttribute("cart")).thenReturn(cart);

        try (MockedConstruction<CustomerDAO> customers = mockConstruction(
                     CustomerDAO.class,
                     (dao, context) -> when(dao.doRetriveById(7)).thenReturn(customer));
             MockedConstruction<ProductDAO> products = mockConstruction(
                     ProductDAO.class,
                     (dao, context) -> when(dao.doRetrieveById("book-1")).thenReturn(product));
             MockedConstruction<CartDAO> carts = mockConstruction(CartDAO.class)) {
            new CartController().doGet(request, response);

            verify(carts.constructed().get(0)).doUpdateQuantity(cart, product, 1);
            verify(carts.constructed().get(0), org.mockito.Mockito.never())
                    .removeFromCart(org.mockito.ArgumentMatchers.any(),
                            org.mockito.ArgumentMatchers.any());
        }

        assertEquals(1, cart.getCart().get(product));
        verify(session).setAttribute("cart", cart);
    }

    @Test
    void loggedInRemoveDeletesPersistentLine() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        CustomerBean customer = customer(7);
        ProductBean product = product("book-1");
        CartBean cart = new CartBean();
        cart.add(product);
        when(request.getSession()).thenReturn(session);
        when(request.getParameter("op")).thenReturn("remove");
        when(request.getParameter("productId")).thenReturn("book-1");
        when(session.getAttribute("loggedUser")).thenReturn(customer);
        when(session.getAttribute("cart")).thenReturn(cart);

        try (MockedConstruction<CustomerDAO> customers = mockConstruction(
                     CustomerDAO.class,
                     (dao, context) -> when(dao.doRetriveById(7)).thenReturn(customer));
             MockedConstruction<ProductDAO> products = mockConstruction(
                     ProductDAO.class,
                     (dao, context) -> when(dao.doRetrieveById("book-1")).thenReturn(product));
             MockedConstruction<CartDAO> carts = mockConstruction(CartDAO.class)) {
            new CartController().doGet(request, response);

            verify(carts.constructed().get(0)).removeFromCart(cart, product);
        }

        assertTrue(cart.getCart().isEmpty());
    }

    private CustomerBean customer(int id) {
        CustomerBean customer = new CustomerBean();
        customer.setCustomerId(id);
        return customer;
    }

    private ProductBean product(String id) {
        ProductBean product = new ProductBean();
        product.setProductId(id);
        return product;
    }
}
