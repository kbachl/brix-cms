package org.brixcms;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.apache.wicket.ajax.WicketAjaxResourceReference;
import org.apache.wicket.util.tester.WicketTester;
import org.brixcms.auth.AuthorizationStrategy;
import org.brixcms.config.BrixConfig;
import org.brixcms.plugin.site.picker.reference.QueryParametersTab;
import org.brixcms.web.admin.res.AdminPanelResources;
import org.brixcms.web.nodepage.BrixPageParameters;
import org.junit.After;
import org.junit.Test;

public class BrixApplicationTest {
    private final WicketTester tester = new WicketTester();
    private final Brix brix = new Brix(new BrixConfig(null, null, null)) {
        @Override
        public AuthorizationStrategy newAuthorizationStrategy() {
            return null;
        }
    };

    @After
    public void tearDown() {
        tester.destroy();
    }

    @Test
    public void usesNativeWicketAjax() {
        brix.attachTo(tester.getApplication());
        var scripts = tester.getApplication().getJavaScriptLibrarySettings();
        assertSame(WicketAjaxResourceReference.get(), scripts.getWicketAjaxReference());
    }

    @Test
    public void rendersAdminGridWithoutJQuery() {
        brix.attachTo(tester.getApplication());
        var panel = new QueryParametersTab("parameters") {
            @Override
            protected BrixPageParameters getPageParameters() {
                return new BrixPageParameters();
            }
        };
        panel.add(new AdminPanelResources());
        tester.startComponentInPage(panel);

        String html = tester.getLastResponse().getDocument();
        assertTrue(html.contains("wicket-ajax"));
        assertTrue(html.contains("yahoo"));
        assertFalse(html.contains("jquery"));
        assertFalse(html.contains("script-jq"));
        assertFalse(html.lines().anyMatch(line -> line.contains("<script") && line.contains("bootstrap")));
    }
}
