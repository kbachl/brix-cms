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

package org.brixcms.plugin.menu.tile.fulltree;

import javax.jcr.Node;

import org.apache.wicket.util.tester.WicketTester;
import org.brixcms.jcr.api.JcrNode;
import org.brixcms.jcr.api.JcrNodeIterator;
import org.brixcms.jcr.api.JcrProperty;
import org.brixcms.jcr.api.JcrSession;
import org.brixcms.jcr.wrapper.BrixNode;
import org.easymock.EasyMock;
import org.junit.Test;

public class MenuRendererTest {
    @Test
    public void rendersEmptyMenuWithItsCssClass() {
        WicketTester tester = new WicketTester();
        try {
            JcrNodeIterator children = EasyMock.createMock(JcrNodeIterator.class);
            EasyMock.expect(children.hasNext()).andReturn(false);
            EasyMock.replay(children);
            BrixNode menu = new BrixNode(EasyMock.createNiceMock(Node.class),
                    EasyMock.createNiceMock(JcrSession.class)) {
                @Override
                public boolean hasProperty(String name) {
                    return false;
                }

                @Override
                public boolean hasNode(String name) {
                    return "menu".equals(name);
                }

                @Override
                public JcrNode getNode(String name) {
                    return this;
                }

                @Override
                public JcrNodeIterator getNodes(String namePattern) {
                    return children;
                }
            };
            JcrProperty menuProperty = EasyMock.createMock(JcrProperty.class);
            JcrProperty cssProperty = EasyMock.createMock(JcrProperty.class);
            EasyMock.expect(menuProperty.getNode()).andReturn(menu);
            EasyMock.expect(cssProperty.getString()).andReturn("navigation").anyTimes();
            EasyMock.replay(menuProperty, cssProperty);
            BrixNode tile = new BrixNode(EasyMock.createNiceMock(Node.class),
                    EasyMock.createNiceMock(JcrSession.class)) {
                @Override
                public boolean hasProperty(String name) {
                    return "menu".equals(name) || "outerUlCssClass".equals(name);
                }

                @Override
                public JcrProperty getProperty(String name) {
                    return "menu".equals(name) ? menuProperty : cssProperty;
                }
            };

            tester.startComponentInPage(new MenuRenderer("menu", () -> tile));

            tester.assertContains("<ul class=\"navigation\"></ul>");
            EasyMock.verify(children, menuProperty, cssProperty);
        } finally {
            tester.destroy();
        }
    }
}
