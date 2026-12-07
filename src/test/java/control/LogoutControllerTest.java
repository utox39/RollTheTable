package control;

import control.admin.AdminLogoutController;
import org.junit.jupiter.api.Test;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletConfig;
import javax.servlet.ServletContext;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LogoutControllerTest {
    @Test
    void customerLogoutInvalidatesSessionAndForwardsToLogin() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        ServletContext context = mock(ServletContext.class);
        when(request.getSession()).thenReturn(session);
        when(context.getRequestDispatcher("/views/login.jsp")).thenReturn(dispatcher);
        LogoutController controller = new LogoutController();
        initialize(controller, context);

        controller.doPost(request, response);

        verify(session).invalidate();
        verify(dispatcher).forward(request, response);
    }

    @Test
    void adminLogoutInvalidatesSessionAndForwardsToAdminLogin() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        ServletContext context = mock(ServletContext.class);
        when(request.getSession()).thenReturn(session);
        when(context.getRequestDispatcher("/views/admin/login.jsp")).thenReturn(dispatcher);
        AdminLogoutHarness controller = new AdminLogoutHarness();
        initialize(controller, context);

        controller.post(request, response);

        verify(session).invalidate();
        verify(dispatcher).forward(request, response);
    }

    private void initialize(HttpServlet servlet, ServletContext context) throws Exception {
        ServletConfig config = mock(ServletConfig.class);
        when(config.getServletContext()).thenReturn(context);
        servlet.init(config);
    }

    private static class AdminLogoutHarness extends AdminLogoutController {
        void post(HttpServletRequest request, HttpServletResponse response) throws Exception {
            doPost(request, response);
        }
    }
}
