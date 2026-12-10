package control;

import model.bean.ProductBean;
import model.dao.ProductDAO;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletConfig;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ControllerDatabaseBackedFlowTest {
    @Test
    void catalogRendersProductsReturnedByDao() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        ServletContext servletContext = mock(ServletContext.class);
        when(servletContext.getRequestDispatcher("/views/catalog.jsp")).thenReturn(dispatcher);
        CatalogController controller = new CatalogController();
        initialize(controller, servletContext);
        ProductBean product = new ProductBean();

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.doRetriveAll()).thenReturn(Collections.singletonList(product)))) {
            controller.doGet(request, response);
        }

        verify(request).setAttribute("products", Collections.singletonList(product));
        verify(dispatcher).forward(request, response);
    }

    @Test
    void productPageLoadsProductByRequestId() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        ServletContext servletContext = mock(ServletContext.class);
        when(servletContext.getRequestDispatcher("/views/product.jsp")).thenReturn(dispatcher);
        ProductController controller = new ProductController();
        initialize(controller, servletContext);
        ProductBean product = new ProductBean();
        when(request.getParameter("productId")).thenReturn("42");

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.doRetrieveById("42")).thenReturn(product))) {
            controller.doGet(request, response);
        }

        verify(request).setAttribute("product", product);
        verify(dispatcher).forward(request, response);
    }

    @Test
    void homepageLoadsEachProductCollection() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        ProductBean product = new ProductBean();
        when(request.getRequestDispatcher("/index.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> {
                    when(dao.retrieveLatestProducts()).thenReturn(Collections.singletonList(product));
                    when(dao.retrieveDiscountedProducts()).thenReturn(Collections.singletonList(product));
                    when(dao.retrieveMostPurchasedProducts()).thenReturn(Collections.singletonList(product));
                })) {
            new HomepageController().doGet(request, response);
        }

        verify(request).setAttribute("latestProducts", Collections.singletonList(product));
        verify(request).setAttribute("discountedProducts", Collections.singletonList(product));
        verify(request).setAttribute("popularProducts", Collections.singletonList(product));
        verify(request).setAttribute("acclaimedProducts", Collections.singletonList(product));
        verify(dispatcher).forward(request, response);
    }

    @Test
    void searchSerializesResultsAsJson() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        StringWriter body = new StringWriter();
        when(request.getParameter("query")).thenReturn("book");
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.searchProduct("book")).thenReturn(Collections.emptyList()))) {
            new SearchController().doGet(request, response);
        }

        verify(response).setContentType("application/json");
        verify(response).setCharacterEncoding("UTF-8");
        assertEquals("[]", body.toString());
    }

    private void initialize(javax.servlet.http.HttpServlet servlet, ServletContext servletContext)
            throws javax.servlet.ServletException {
        ServletConfig config = mock(ServletConfig.class);
        when(config.getServletContext()).thenReturn(servletContext);
        servlet.init(config);
    }
}
