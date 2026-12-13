package com.sms;

import com.sms.controller.AppController;
import com.sms.controller.ApplicationContext;
import com.sms.database.DatabaseManager;
import com.sms.view.LoginFrame;
import com.sms.view.MainFrame;
import com.sms.view.panels.*;
import com.sms.view.theme.Theme;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies Swing UI components and panels instantiate and refresh cleanly,
 * and confirms MainFrame blocks unauthorized creation.
 */
class SwingPanelsSmokeTest {
    @TempDir
    Path tempDir;

    @Test
    void testPanelsAndSecurityGuard() throws Exception {
        ApplicationContext ctx = new ApplicationContext(new DatabaseManager(tempDir.resolve("ui_test.db").toString()));
        AppController controller = new AppController(ctx);
        Theme.applyGlobalDefaults();

        // MainFrame must reject unauthenticated access
        assertThrows(IllegalStateException.class, () -> new MainFrame(controller, ctx));

        // Login succeeds
        ctx.getAuthService().login("admin", "Admin@123".toCharArray());

        if (GraphicsEnvironment.isHeadless()) {
            // Even in headless mode, non-Window panels can instantiate and refresh cleanly
            DashboardPanel dp = new DashboardPanel(ctx);
            dp.refreshData();
            StudentsPanel sp = new StudentsPanel(ctx, (m, ok) -> {});
            sp.refreshData();
            DepartmentsPanel deptP = new DepartmentsPanel(ctx, (m, ok) -> {});
            deptP.refreshData();
            CoursesPanel cp = new CoursesPanel(ctx, (m, ok) -> {});
            cp.refreshData();
            AttendancePanel ap = new AttendancePanel(ctx, (m, ok) -> {});
            ap.refreshData();
            AcademicRecordsPanel arp = new AcademicRecordsPanel(ctx, (m, ok) -> {});
            arp.refreshData();
            ReportsPanel rp = new ReportsPanel(ctx, (m, ok) -> {});
            rp.refreshData();
            SettingsPanel setP = new SettingsPanel(ctx, (m, ok) -> {}, () -> {});
            setP.refreshData();
            return;
        }

        AtomicReference<Throwable> edtError = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                LoginFrame loginFrame = new LoginFrame(controller, ctx);
                MainFrame mainFrame = new MainFrame(controller, ctx);
                assertTrue(mainFrame.getWidth() >= 1024);
                mainFrame.dispose();
                loginFrame.dispose();
            } catch (Throwable t) {
                edtError.set(t);
            }
        });
        assertNull(edtError.get(), () -> "EDT UI error: " + edtError.get());
    }
}
