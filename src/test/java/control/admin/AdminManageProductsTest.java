package control.admin;

import model.bean.ProductBean;
import model.dao.ProductDAO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;

import javax.servlet.RequestDispatcher;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminManageProductsTest {
    @Test
    void showsProductListWhenOperationIsMissing() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getParameter("op")).thenReturn(null);
        when(request.getRequestDispatcher("/views/admin/secure/products.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<ProductDAO> construction = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.doRetriveAll()).thenReturn(Collections.emptyList()))) {
            new AdminManageProducts().doGet(request, response);
            verify(construction.constructed().get(0)).doRetriveAll();
        }

        verify(request).setAttribute("products", Collections.emptyList());
        verify(dispatcher).forward(request, response);
    }

    @Test
    void editLoadsProductWhenFound() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        ProductBean product = new ProductBean();
        when(request.getParameter("op")).thenReturn("edit");
        when(request.getParameter("id")).thenReturn("42");
        when(request.getRequestDispatcher("/views/admin/secure/editProduct.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.doRetrieveById("42")).thenReturn(product))) {
            new AdminManageProducts().doGet(request, response);
        }

        verify(request).setAttribute("product", product);
        verify(dispatcher).forward(request, response);
    }

    @Test
    void editRedirectsWhenProductDoesNotExist() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("op")).thenReturn("edit");
        when(request.getParameter("id")).thenReturn("42");
        when(request.getContextPath()).thenReturn("/shop");

        try (MockedConstruction<ProductDAO> ignored = mockConstruction(
                ProductDAO.class,
                (dao, context) -> when(dao.doRetrieveById("42")).thenReturn(null))) {
            new AdminManageProducts().doGet(request, response);
        }

        verify(response).sendRedirect("/shop/admin/secure/manageProducts?error=notfound");
    }

    @Test
    void addBuildsProductFromRequestAndPersistsIt() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("op")).thenReturn("add");
        productParameters(request);
        when(request.getContextPath()).thenReturn("/shop");

        try (MockedConstruction<ProductDAO> construction = mockConstruction(ProductDAO.class)) {
            new AdminManageProducts().doGet(request, response);
            ArgumentCaptor<ProductBean> product = ArgumentCaptor.forClass(ProductBean.class);
            verify(construction.constructed().get(0)).doSave(product.capture());
            assertEquals("Book", product.getValue().getName());
            assertEquals(10.0, product.getValue().getSalePrice());
            assertEquals(ProductBean.SaleStatus.ON_SALE, product.getValue().getSalesStatus());
        }

        verify(response).sendRedirect("/shop/admin/secure/manageProducts");
    }

    @Test
    void updateBuildsProductAndUsesItsId() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("op")).thenReturn("update");
        productParameters(request);
        when(request.getParameter("product_id")).thenReturn("42");
        when(request.getContextPath()).thenReturn("/shop");

        try (MockedConstruction<ProductDAO> construction = mockConstruction(ProductDAO.class)) {
            new AdminManageProducts().doGet(request, response);
            ArgumentCaptor<ProductBean> product = ArgumentCaptor.forClass(ProductBean.class);
            verify(construction.constructed().get(0)).doUpdate(product.capture(), org.mockito.ArgumentMatchers.eq(42));
            assertEquals("42", product.getValue().getProductId());
        }

        verify(response).sendRedirect("/shop/admin/secure/manageProducts");
    }

    @Test
    void deletePersistsProductIdAndRedirects() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("op")).thenReturn("del");
        when(request.getParameter("id")).thenReturn("42");
        when(request.getContextPath()).thenReturn("/shop");

        try (MockedConstruction<ProductDAO> construction = mockConstruction(ProductDAO.class)) {
            new AdminManageProducts().doGet(request, response);
            verify(construction.constructed().get(0)).doDelete(42);
        }

        verify(response).sendRedirect("/shop/admin/secure/manageProducts");
    }

    @Test
    void invalidNumericProductValueReturnsBadRequest() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("op")).thenReturn("add");
        when(request.getParameter("purchase_price")).thenReturn("not-a-number");

        new AdminManageProducts().doGet(request, response);

        verify(response).sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid numeric parameter.");
    }

    private void productParameters(HttpServletRequest request) {
        when(request.getParameter("name")).thenReturn("Book");
        when(request.getParameter("vendor")).thenReturn("Publisher");
        when(request.getParameter("purchase_price")).thenReturn("5.0");
        when(request.getParameter("sale_price")).thenReturn("10.0");
        when(request.getParameter("iva")).thenReturn("22.0");
        when(request.getParameter("description")).thenReturn("A book");
        when(request.getParameter("stock_quantity")).thenReturn("8");
        when(request.getParameter("discount")).thenReturn("20.0");
        when(request.getParameter("category")).thenReturn("Books");
        when(request.getParameter("minimum_age")).thenReturn("0");
        when(request.getParameter("barcode")).thenReturn("123");
        when(request.getParameter("sale_status")).thenReturn("ON_SALE");
        when(request.getParameter("images_path")).thenReturn("/book.jpg");
    }
}
