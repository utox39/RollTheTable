package control.admin;

import model.bean.ProductBean;
import model.bean.AdminBean;
import model.dao.AdminDAO;
import model.dao.ProductDAO;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletConfig;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.Collections;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminControllerFlowTest {
    @Test
    void adminPanelForwardsToPanelView() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher("/views/admin/secure/adminPanel.jsp")).thenReturn(dispatcher);

        new AdminPanelController().doGet(request, response);

        verify(response).setContentType("text/html");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void adminPanelPostUsesSameView() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher("/views/admin/secure/adminPanel.jsp")).thenReturn(dispatcher);

        new AdminPanelController().doPost(request, response);

        verify(response).setContentType("text/html");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void adminCatalogLoadsProductsAndForwards() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        ServletContext servletContext = mock(ServletContext.class);
        when(servletContext.getRequestDispatcher("/views/admin/secure/catalog.jsp")).thenReturn(dispatcher);
        AdminCatalogController controller = new AdminCatalogController();
        ServletConfig config = mock(ServletConfig.class);
        when(config.getServletContext()).thenReturn(servletContext);
        controller.init(config);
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
    void manageProductsShowsAddFormWithoutDatabaseAccess() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getParameter("op")).thenReturn("showAddForm");
        when(request.getRequestDispatcher("/views/admin/secure/addProduct.jsp")).thenReturn(dispatcher);

        new AdminManageProducts().doGet(request, response);

        verify(dispatcher).forward(request, response);
    }

    @Test
    void manageProductsRedirectsForAnUnknownOperation() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getParameter("op")).thenReturn("unknown");
        when(request.getContextPath()).thenReturn("/shop");

        new AdminManageProducts().doGet(request, response);

        verify(response).sendRedirect("/shop/admin/secure/manageProducts?error=invalid_op");
    }

    @Test
    void adminLoginShowsFormOnGet() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getRequestDispatcher("/views/admin/login.jsp")).thenReturn(dispatcher);

        new AdminLoginController().doGet(request, response);

        verify(response).setContentType("text/html");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void adminLoginHandlesInvalidCredentials() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getParameter("login")).thenReturn("admin");
        when(request.getParameter("password")).thenReturn("wrong");
        when(request.getRequestDispatcher("/views/admin/login.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<AdminDAO> ignored = mockConstruction(
                AdminDAO.class,
                (dao, context) -> when(dao.authenticate(
                        org.mockito.ArgumentMatchers.eq("admin"),
                        org.mockito.ArgumentMatchers.anyString()
                )).thenReturn(null))) {
            new AdminLoginController().doPost(request, response);
        }

        verify(request).setAttribute("loginError", "Username o Password incorrette.");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void adminLoginShowsErrorWhenDaoFails() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getParameter("login")).thenReturn("admin");
        when(request.getParameter("password")).thenReturn("secret");
        when(request.getRequestDispatcher("/views/admin/login.jsp")).thenReturn(dispatcher);

        try (MockedConstruction<AdminDAO> ignored = mockConstruction(
                AdminDAO.class,
                (dao, context) -> when(dao.authenticate(
                        org.mockito.ArgumentMatchers.eq("admin"),
                        org.mockito.ArgumentMatchers.anyString()
                )).thenThrow(new java.sql.SQLException("offline")))) {
            new AdminLoginController().doPost(request, response);
        }

        verify(request).setAttribute("loginError", "Username o Password incorrette.");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void adminLoginCreatesAuthenticatedAdminSession() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession oldSession = mock(HttpSession.class);
        HttpSession newSession = mock(HttpSession.class);
        AdminBean admin = new AdminBean();
        admin.setPswHash("secret-hash");
        when(request.getParameter("login")).thenReturn("admin");
        when(request.getParameter("password")).thenReturn("secret");
        when(request.getSession()).thenReturn(oldSession);
        when(request.getSession(true)).thenReturn(newSession);
        when(request.getContextPath()).thenReturn("/shop");

        try (MockedConstruction<AdminDAO> ignored = mockConstruction(
                AdminDAO.class,
                (dao, context) -> when(dao.authenticate(
                        org.mockito.ArgumentMatchers.eq("admin"),
                        org.mockito.ArgumentMatchers.anyString()
                )).thenReturn(admin))) {
            new AdminLoginController().doPost(request, response);
        }

        verify(oldSession).removeAttribute("loggedAdmin");
        verify(oldSession).invalidate();
        verify(newSession).setAttribute("loggedAdmin", admin);
        verify(newSession).setAttribute("isAdmin", true);
        verify(response).sendRedirect("/shop/admin/secure/panel");
    }
}
