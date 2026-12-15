/**
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.brixcms.plugin.menu;

import static org.easymock.EasyMock.createNiceMock;
import static org.easymock.EasyMock.expect;
import static org.easymock.EasyMock.replay;
import static org.easymock.EasyMock.verify;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import javax.jcr.Node;
import javax.jcr.RepositoryException;

import org.apache.wicket.util.tester.WicketTester;
import org.brixcms.Brix;
import org.brixcms.Plugin;
import org.brixcms.auth.AuthorizationStrategy;
import org.brixcms.config.BrixConfig;
import org.brixcms.jcr.api.JcrSession;
import org.brixcms.jcr.api.JcrWorkspace;
import org.brixcms.jcr.wrapper.BrixNode;
import org.brixcms.workspace.Workspace;
import org.junit.After;
import org.junit.Test;

public class ManageMenuPanelTest {
    private final WicketTester tester = new WicketTester();

    @After
    public void tearDown() {
        tester.destroy();
    }

    @Test
    public void invalidSaveDoesNotInterfereWithDelete() throws RepositoryException {
        Workspace workspace = createNiceMock(Workspace.class);
        JcrWorkspace jcrWorkspace = createNiceMock(JcrWorkspace.class);
        JcrSession session = createNiceMock(JcrSession.class);
        Node delegate = createNiceMock(Node.class);
        BrixNode node = new BrixNode(delegate, session);
        expect(workspace.getId()).andStubReturn("test");
        expect(jcrWorkspace.getName()).andStubReturn("test");
        expect(session.getWorkspace()).andStubReturn(jcrWorkspace);
        expect(delegate.getPath()).andStubReturn("/menu");
        expect(session.nodeExists("/menu")).andStubReturn(true);
        expect(session.getNode("/menu")).andStubReturn(node);
        delegate.remove();
        session.save();
        replay(workspace, jcrWorkspace, session, delegate);

        Brix brix = new Brix(new BrixConfig(null, null, null)) {
            @Override
            public AuthorizationStrategy newAuthorizationStrategy() {
                return null;
            }

            @Override
            public JcrSession getCurrentSession(String workspace) {
                return session;
            }
        };
        brix.getConfig().getRegistry().register(Plugin.POINT, new MenuPlugin(brix) {
            @Override
            public BrixNode saveMenu(Menu menu, String workspaceId, BrixNode current) {
                assertNull(current);
                assertEquals("Main", menu.getName());
                return node;
            }
        });
        brix.attachTo(tester.getApplication());
        tester.startComponentInPage(new ManageMenuPanel("menus", () -> workspace));

        String form = "menus:editor:form";
        tester.newFormTester(form).setValue("name", "Main").submitLink("save", false);
        tester.assertVisible(form + ":delete");
        assertTrue("Browser validation would leave the failed SubmitLink action in the form",
                tester.getTagByWicketId("form").hasAttribute("novalidate"));

        tester.newFormTester(form).setValue("name", "").submitLink("save", false);
        assertTrue(tester.getComponentFromLastRenderedPage(form + ":name").hasErrorMessage());

        tester.newFormTester(form).setValue("name", "Corrected").submitLink("delete", false);
        tester.assertNoErrorMessage();
        tester.assertInvisible(form + ":delete");
        verify(delegate, session);
    }
}
