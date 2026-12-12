package org.brixcms;

import static org.junit.Assert.assertSame;

import org.apache.wicket.request.resource.JavaScriptResourceReference;
import org.apache.wicket.resource.JQueryResourceReference;
import org.apache.wicket.util.tester.WicketTester;
import org.brixcms.auth.AuthorizationStrategy;
import org.brixcms.config.BrixConfig;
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
    public void usesJQuery3ForTheAdminGridByDefault() {
        brix.attachTo(tester.getApplication());
        assertSame(JQueryResourceReference.getV3(), tester.getApplication().getJavaScriptLibrarySettings().getJQueryReference());
    }

    @Test
    public void preservesCustomJQueryReference() {
        var scripts = tester.getApplication().getJavaScriptLibrarySettings();
        var custom = new JavaScriptResourceReference(getClass(), "custom-jquery.js");
        scripts.setJQueryReference(custom);
        brix.attachTo(tester.getApplication());
        assertSame(custom, scripts.getJQueryReference());
    }
}
