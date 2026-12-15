package org.brixcms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Locale;

import javax.jcr.Node;
import javax.jcr.RepositoryException;

import org.apache.wicket.ajax.WicketAjaxResourceReference;
import org.apache.wicket.util.tester.WicketTester;
import org.brixcms.auth.AuthorizationStrategy;
import org.brixcms.config.BrixConfig;
import org.brixcms.jcr.api.JcrSession;
import org.brixcms.jcr.wrapper.BrixNode;
import org.brixcms.plugin.site.admin.RenamePanel;
import org.brixcms.plugin.site.folder.CreateFolderPanel;
import org.brixcms.plugin.site.page.PageSiteNodePlugin;
import org.brixcms.plugin.site.page.admin.CreatePageOrTemplatePanel;
import org.brixcms.plugin.site.picker.reference.QueryParametersTab;
import org.brixcms.plugin.site.resource.managers.text.CreateTextResourcePanel;
import org.brixcms.web.admin.res.AdminPanelResources;
import org.brixcms.web.nodepage.BrixPageParameters;
import org.easymock.EasyMock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class BrixApplicationTest {
    private final WicketTester tester = new WicketTester();
    private final Brix brix = new Brix(new BrixConfig(null, null, null)) {
        @Override
        public AuthorizationStrategy newAuthorizationStrategy() {
            return null;
        }
    };

    @Before
    public void setUp() {
        brix.attachTo(tester.getApplication());
    }

    @After
    public void tearDown() {
        tester.destroy();
    }

    @Test
    public void usesNativeWicketAjax() {
        var scripts = tester.getApplication().getJavaScriptLibrarySettings();
        assertSame(WicketAjaxResourceReference.get(), scripts.getWicketAjaxReference());
    }

    @Test
    public void preservesLocalizedNamePlaceholders() throws RepositoryException {
        tester.getSession().setLocale(Locale.GERMAN);
        var folder = tester.startComponentInPage(new CreateFolderPanel("folder", new BrixNodeModel<>(), null));
        assertEquals(folder.getString("name"), tester.getTagByWicketId("name").getAttribute("placeholder"));

        var page = tester.startComponentInPage(new CreatePageOrTemplatePanel("page", new BrixNodeModel<>(), PageSiteNodePlugin.TYPE, null));
        assertEquals(page.getString("name"), tester.getTagByWicketId("name").getAttribute("placeholder"));

        Node delegate = EasyMock.createMock(Node.class);
        EasyMock.expect(delegate.getName()).andReturn("original");
        EasyMock.replay(delegate);
        BrixNode node = new BrixNode(delegate, EasyMock.createNiceMock(JcrSession.class));
        var rename = tester.startComponentInPage(new RenamePanel("rename", () -> node) {
            @Override
            protected void onLeave() {
            }
        });
        assertEquals(rename.getString("newName"), tester.getTagByWicketId("newName").getAttribute("placeholder"));
    }

    @Test
    public void validatesTextResourceFieldsOnServerWithoutHtmlPatterns() {
        tester.startComponentInPage(new CreateTextResourcePanel("resource", new BrixNodeModel<>(), null));
        assertFalse(tester.getTagByWicketId("fileName").hasAttribute("pattern"));
        assertFalse(tester.getTagByWicketId("mimeType").hasAttribute("pattern"));

        tester.newFormTester("resource:form").setValue("fileName", "bad/name").setValue("editor:mimeType", "image/png")
                .submitLink("save", false);
        assertTrue(tester.getComponentFromLastRenderedPage("resource:form:fileName").hasErrorMessage());
        assertTrue(tester.getComponentFromLastRenderedPage("resource:form:editor:mimeType").hasErrorMessage());
    }

    @Test
    public void rendersAdminGridWithoutJQuery() {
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
        assertTrue(html.contains("res/script.js"));
        assertTrue(html.indexOf("grid-edit-keys.js") > html.indexOf("res/script.js"));
        assertFalse(html.contains("jquery"));
        assertFalse(html.contains("script-jq"));
        assertFalse(html.lines().anyMatch(line -> line.contains("<script") && line.contains("bootstrap")));
    }
}
